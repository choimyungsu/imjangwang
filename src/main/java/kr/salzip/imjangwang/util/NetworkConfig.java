package kr.salzip.imjangwang.util;

import kr.salzip.imjangwang.dao.SiteConfigDao;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * 전철노선도(카카오 지도) 화면 전용 설정.
 *
 * <p><b>카카오 JavaScript 키는 소스·WAR 에 넣지 않습니다.</b>
 * WAR 밖의 별도 파일에 두고 여기서 읽어 화면에 주입합니다.
 * (키가 코드에 커밋되면 저장소를 보는 누구나 사용할 수 있게 됩니다)</p>
 *
 * <p>탐색 순서 (앞에 있을수록 우선)</p>
 * <ol>
 *   <li>시스템 프로퍼티 {@code -DKAKAO_JS_KEY=...}</li>
 *   <li>환경변수 {@code KAKAO_JS_KEY}</li>
 *   <li>{@code -Dimjangwang.network.config=/경로/network.properties}</li>
 *   <li>{@code $CATALINA_BASE/conf/network.properties}</li>
 *   <li>{@code $CATALINA_BASE/conf/imjangwang.properties}</li>
 *   <li>classpath:network.properties — <b>로컬 개발 전용</b>. WAR 에는 포함되지 않습니다.</li>
 * </ol>
 *
 * <p>파일을 고치면 <b>서버 재시작 없이</b> 최대 60초 안에 반영됩니다.</p>
 */
public final class NetworkConfig {

    /** network.properties 에서 사용하는 키 이름. */
    public static final String KEY_KAKAO_JS = "kakao.javascript.key";

    /** 파일 재확인 주기 (ms). */
    private static final long TTL_MS = 60_000L;

    private static final Properties PROPS = new Properties();
    private static String source = null;
    private static long loadedAt = 0L;

    /** 관리자 화면에서 저장한 DB 값 (site_config). */
    private static String dbKey = null;

    private NetworkConfig() {
    }

    /**
     * 카카오 JavaScript 키. 없으면 빈 문자열.
     *
     * <p>우선순위: 시스템 프로퍼티/환경변수 → <b>관리자 화면 저장값(DB)</b> → 설정 파일.</p>
     */
    public static String kakaoJsKey() {
        // 1) 시스템 프로퍼티 / 환경변수 우선 (서버 관리자가 강제 지정)
        String direct = System.getProperty("KAKAO_JS_KEY");
        if (direct == null || direct.trim().isEmpty()) {
            direct = System.getenv("KAKAO_JS_KEY");
        }
        if (direct != null && !direct.trim().isEmpty()) {
            return direct.trim();
        }

        // 2) DB(관리자 저장) → 3) 설정 파일 (60초마다 재확인)
        refreshIfNeeded();
        if (dbKey != null && !dbKey.trim().isEmpty()) {
            return dbKey.trim();
        }
        String v = PROPS.getProperty(KEY_KAKAO_JS);
        return v == null ? "" : v.trim();
    }

    /**
     * 캐시를 즉시 무효화합니다.
     * 관리자 화면에서 키를 저장한 직후 호출하면 재시작 없이 바로 반영됩니다.
     */
    public static synchronized void invalidate() {
        loadedAt = 0L;
    }

    /** 키가 준비되어 있는지. */
    public static boolean hasKakaoJsKey() {
        return !kakaoJsKey().isEmpty();
    }

    /** 어느 파일에서 읽었는지 (진단용, 없으면 null). */
    public static String configSource() {
        refreshIfNeeded();
        return source;
    }

    private static synchronized void refreshIfNeeded() {
        long now = System.currentTimeMillis();
        if (loadedAt > 0L && (now - loadedAt) < TTL_MS) {
            return;
        }
        loadedAt = now;
        PROPS.clear();
        source = null;
        dbKey = null;
        loadDb();
        load();
    }

    /**
     * 관리자 화면에서 저장한 키를 DB 에서 읽습니다.
     *
     * <p>테이블이 없거나 값이 비어 있으면 아무 것도 하지 않고
     * 설정 파일 폴백으로 넘어갑니다.</p>
     */
    private static void loadDb() {
        try {
            String v = new SiteConfigDao().get(SiteConfigDao.KEY_KAKAO_JS);
            if (v != null && !v.trim().isEmpty()) {
                dbKey = v.trim();
                if (source == null) {
                    source = "db:iw_site_config";
                }
            }
        } catch (Throwable ignore) {
            // DB 미설정/미생성 → 파일 폴백
        }
    }

    /** 관리자 화면에서 키를 저장할 때 사용합니다. */
    public static void saveKakaoJsKey(String key) {
        new SiteConfigDao().put(SiteConfigDao.KEY_KAKAO_JS, key == null ? "" : key.trim());
        invalidate();
    }

    /** 관리자 화면 표시용 — 저장된 키(마스킹 없음). */
    public static String storedKakaoJsKey() {
        return kakaoJsKey();
    }

    private static void load() {
        // 1) -Dimjangwang.network.config=/path/network.properties
        String explicit = System.getProperty("imjangwang.network.config");
        if (explicit != null && !explicit.trim().isEmpty()) {
            if (loadFrom(Paths.get(explicit.trim()))) {
                source = explicit.trim();
                return;
            }
        }

        // 2) $CATALINA_BASE/conf/{network,imjangwang}.properties
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isEmpty()) {
            for (String name : new String[]{"network.properties", "imjangwang.properties"}) {
                Path p = Paths.get(catalinaBase, "conf", name);
                if (loadFrom(p)) {
                    source = p.toString();
                    return;
                }
            }
        }

        // 3) classpath (로컬 개발 전용 — WAR 에는 포함되지 않음)
        try (InputStream in = NetworkConfig.class.getClassLoader().getResourceAsStream("network.properties")) {
            if (in != null) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                source = "classpath:network.properties";
            }
        } catch (Exception ignore) {
            // 없거나 깨져도 화면은 뜨고, 키 입력창이 대신 표시됩니다.
        }
    }

    private static boolean loadFrom(Path path) {
        try {
            if (path == null || !Files.isReadable(path)) {
                return false;
            }
            try (InputStream in = Files.newInputStream(path)) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
