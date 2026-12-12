package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.util.Db;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * iw_site_config 접근 객체 (사이트명·로고·헤드라인 개수·유튜브 주소 등).
 */
public class SiteConfigDao {

    /**
     * 내장 로고 경로.
     * DB(iw_site_config)에 site.logo 값이 없거나 비어 있어도 헤더 로고 이미지가
     * 사라지지 않도록 코드 기본값으로 항상 이 경로를 사용합니다.
     */
    public static final String DEFAULT_LOGO = "/assets/images/logo-imjangwang.png";

    /** site.logo 를 이 값으로 저장하면 텍스트 로고로 강제합니다. */
    public static final String LOGO_TEXT_SENTINEL = "-";

    /**
     * 카카오 지도 JavaScript 키를 담는 설정 키.
     *
     * <p>관리자 화면(/admin/settings)에서 저장합니다.
     * WAR·소스에는 절대 넣지 않고 DB(또는 서버 설정 파일)에서만 읽습니다.</p>
     */
    public static final String KEY_KAKAO_JS = "network.kakao.javascript.key";

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<String, String>();

    static {
        DEFAULTS.put("site.name", "임장왕");
        DEFAULTS.put("site.tagline", "지역 개발 정보 아카이브");
        DEFAULTS.put("site.description", "철도·도로·개발·부동산 이슈를 지역별로 축적하는 임장 정보 아카이브.");
        DEFAULTS.put("site.logo", DEFAULT_LOGO);
        DEFAULTS.put("main.headline.count", "1");
        DEFAULTS.put("main.news.count", "6");
        DEFAULTS.put("site.youtube.channel", "https://www.youtube.com/");
        DEFAULTS.put("site.cafe.url", "");
        DEFAULTS.put("site.footer.text", "임장왕은 지역 개발 이슈를 기록하는 정보 아카이브입니다.");
        DEFAULTS.put("site.analytics.id", "");
    }

    public Map<String, String> loadAll() {
        Map<String, String> map = new LinkedHashMap<String, String>(DEFAULTS);
        try {
            Db.query("SELECT config_key, config_value FROM iw_site_config", rs -> {
                map.put(rs.getString("config_key"), rs.getString("config_value"));
                return null;
            });
        } catch (RuntimeException e) {
            // 테이블 미생성 시 기본값 사용
        }
        /*
         * DB 값이 빈 문자열이면 기본값을 유지합니다.
         * 과거 시드(02_initial_data.sql)에서 site.logo 를 '' 로 넣은 환경에서는
         * 이 보정이 없으면 헤더가 영원히 텍스트 로고로만 나옵니다.
         */
        for (Map.Entry<String, String> e : DEFAULTS.entrySet()) {
            String v = map.get(e.getKey());
            String def = e.getValue();
            if (def != null && !def.trim().isEmpty() && (v == null || v.trim().isEmpty())) {
                map.put(e.getKey(), def);
            }
        }
        // 텍스트 로고 강제 센티널 처리
        if (LOGO_TEXT_SENTINEL.equals(map.get("site.logo"))) {
            map.put("site.logo", "");
        }
        return map;
    }

    public String get(String key) {
        String v = null;
        try {
            v = Db.queryOne("SELECT config_value FROM iw_site_config WHERE config_key = ?",
                    rs -> rs.getString(1), key);
        } catch (RuntimeException ignore) {
            // noop
        }
        if (LOGO_TEXT_SENTINEL.equals(v)) {
            return "";
        }
        // 빈 값이면 기본값으로 보정 (site.logo 등이 '' 로 저장된 경우 대비)
        if (v == null || v.trim().isEmpty()) {
            String def = DEFAULTS.get(key);
            if (def != null && !def.trim().isEmpty()) {
                return def;
            }
            return v;
        }
        return v;
    }

    public void put(String key, String value) {
        String sql = "INSERT INTO iw_site_config (config_key, config_value) VALUES (?,?) "
                + "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value)";
        Db.update(sql, key, value);
    }

    public void putAll(Map<String, String> values) {
        for (Map.Entry<String, String> e : values.entrySet()) {
            if (e.getKey() != null && e.getKey().startsWith("site.")
                    || e.getKey() != null && e.getKey().startsWith("main.")) {
                put(e.getKey(), e.getValue() == null ? "" : e.getValue());
            }
        }
    }

    public Map<String, String> defaults() {
        return new LinkedHashMap<String, String>(DEFAULTS);
    }
}
