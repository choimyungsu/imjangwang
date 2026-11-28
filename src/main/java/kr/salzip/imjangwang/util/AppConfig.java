package kr.salzip.imjangwang.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 애플리케이션 설정 + HikariCP 기반 JDBC 커넥션 풀.
 *
 * <p>설정 우선순위 (앞에 있을수록 우선)</p>
 * <ol>
 *   <li>시스템 프로퍼티 {@code -DDB_URL=...}</li>
 *   <li>환경변수 {@code DB_URL=...}</li>
 *   <li>외부 설정 파일 — WAR 밖에 두어 재배포해도 유지됩니다.
 *     <ul>
 *       <li>{@code -Dimjangwang.config=/경로/db.properties}</li>
 *       <li>{@code $CATALINA_BASE/conf/db.properties}</li>
 *       <li>{@code $CATALINA_BASE/conf/imjangwang.properties}</li>
 *     </ul>
 *   </li>
 *   <li>classpath:db.properties — <b>로컬 개발 전용</b>. WAR 에는 포함되지 않습니다.</li>
 * </ol>
 *
 * <p><b>설정이 없어도 애플리케이션이 기동을 중단하지 않습니다.</b>
 * 설정 누락·DB 접속 실패를 기록해 두었다가 {@link SetupGuardFilter} 가
 * 500 대신 무엇이 잘못됐는지 알려주는 안내 페이지를 보여줍니다.</p>
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();
    private static HikariDataSource dataSource;
    private static boolean loaded = false;

    /** 설정 파일을 찾았는지 여부와 그 경로 (안내 페이지 표시용). */
    private static String configSource = null;
    /** 설정 누락 또는 접속 실패 사유. null 이면 정상. */
    private static String configError = null;
    /** 마지막 접속 실패 예외 (에러코드 기반 진단용). */
    private static Throwable lastError = null;

    private AppConfig() {
    }

    public static synchronized void init() {
        if (dataSource != null) {
            return;
        }
        loadProperties();

        String jdbcUrl = prop("DB_URL", "db.url");
        if (jdbcUrl == null || jdbcUrl.trim().isEmpty()) {
            configError = "DB 접속 정보(db.url)를 찾지 못했습니다. "
                    + "WAR 안에는 설정을 넣지 않으므로 서버에서 직접 지정해야 합니다.";
            dataSource = null;
            loaded = true;
            return;
        }

        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(jdbcUrl);
        cfg.setUsername(prop("DB_USER", "db.user"));
        cfg.setPassword(prop("DB_PASSWORD", "db.password"));

        // 비밀번호에 한글 등 비ASCII 문자가 있을 때만 필요합니다.
        // (MariaDB Connector/J 2.x 는 접속 문자셋으로 비밀번호를 해시하므로
        //  서버가 다른 문자셋으로 저장한 경우 1045 Access denied 가 납니다)
        String pwdCharset = prop("DB_PASSWORD_CHARSET", "db.password.charset");
        if (pwdCharset != null && !pwdCharset.isEmpty()) {
            cfg.addDataSourceProperty("passwordCharacterEncoding", pwdCharset);
        }
        String driver = prop("DB_DRIVER", "db.driver");
        if (driver != null && !driver.isEmpty()) {
            cfg.setDriverClassName(driver);
        }
        cfg.setMaximumPoolSize(intProp("db.pool.maximumPoolSize", 10));
        cfg.setMinimumIdle(intProp("db.pool.minimumIdle", 2));
        cfg.setConnectionTimeout(longProp("db.pool.connectionTimeoutMs", 10000L));
        cfg.setMaxLifetime(longProp("db.pool.maxLifetimeMs", 1800000L));
        cfg.setPoolName("imjangwang-pool");
        cfg.addDataSourceProperty("cachePrepStmts", "true");
        cfg.addDataSourceProperty("prepStmtCacheSize", "250");
        cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        cfg.addDataSourceProperty("useServerPrepStmts", "true");

        // ── 타임존 고정 ────────────────────────────────────────────────
        // Java(LocalDateTime.now / Timestamp)와 DB(NOW() / CURRENT_TIMESTAMP)가
        // 서로 다른 타임존을 쓰면 published_at 이 미래로 저장되어
        // 공개 조건(published_at <= NOW())이 항상 거짓 → 발행 즉시 404 가 됩니다.
        //   예) JVM Asia/Seoul(KST) + DB 세션 UTC → +9시간 미래로 기록
        // 커넥션을 만들 때마다 DB 세션 time_zone 을 JVM 과 같은 오프셋으로 맞춥니다.
        // (오프셋 표기는 mysql.time_zone_name 테이블이 없어도 동작하므로
        //  공유 호스팅에서도 안전합니다)
        cfg.setConnectionInitSql("SET time_zone = '" + sessionTimeZoneOffset() + "'");

        try {
            dataSource = new HikariDataSource(cfg);
            configError = null;
            lastError = null;
        } catch (RuntimeException e) {
            // 비밀번호 오류·DB 미기동 등. 기동을 죽이지 않고 사유만 기록합니다.
            dataSource = null;
            lastError = e;
            configError = rootMessage(e);
            logFailure(jdbcUrl, e);
        }
        loaded = true;
    }

    /**
     * 접속 실패 상세를 톰캣 로그에 남깁니다.
     * (안내 페이지는 공개되므로 화면에는 값을 노출하지 않고 로그에만 기록합니다)
     */
    private static void logFailure(String jdbcUrl, Throwable e) {
        java.util.logging.Logger log =
                java.util.logging.Logger.getLogger("kr.salzip.imjangwang.AppConfig");
        String user = prop("DB_USER", "db.user");
        String pwd = prop("DB_PASSWORD", "db.password");
        log.severe("[imjangwang] DB 접속 실패");
        log.severe("[imjangwang]   설정 파일 : " + (configSource == null ? "없음" : configSource));
        log.severe("[imjangwang]   접속 URL  : " + maskUrl(jdbcUrl));
        log.severe("[imjangwang]   사용자    : " + (user == null ? "(미지정)" : user));
        log.severe("[imjangwang]   비밀번호  : " + (pwd == null ? "(미지정)"
                : "설정됨 (길이 " + pwd.length() + ")"));
        SQLExceptionMeta meta = metaOf(e);
        if (meta != null) {
            log.severe("[imjangwang]   에러코드  : " + meta.code + " / SQLSTATE " + meta.state);
        }
        log.severe("[imjangwang]   원인      : " + rootMessage(e));
    }

    /** JDBC URL 에서 비밀번호 등 민감정보를 제거합니다. */
    static String maskUrl(String url) {
        if (url == null) {
            return "(없음)";
        }
        String s = url.replaceAll("(?i)(password|pwd)=[^&;]*", "$1=***");
        return s;
    }

    /** 예외 체인에서 첫 SQLException 을 찾습니다. */
    static SQLException findSqlException(Throwable t) {
        int depth = 0;
        Throwable cur = t;
        while (cur != null && depth++ < 15) {
            if (cur instanceof SQLException) {
                return (SQLException) cur;
            }
            cur = (cur.getCause() == cur) ? null : cur.getCause();
        }
        return null;
    }

    private static SQLExceptionMeta metaOf(Throwable t) {
        SQLException se = findSqlException(t);
        if (se == null) {
            return null;
        }
        // 래퍼(예: MariaDB 의 1045 + charset 안내)보다 실제 원인 코드를 우선
        SQLException best = se;
        SQLException next = se.getNextException();
        while (next != null) {
            if (next.getErrorCode() != 0) {
                best = next;
            }
            next = next.getNextException();
        }
        return new SQLExceptionMeta(best.getErrorCode(), best.getSQLState());
    }

    private static final class SQLExceptionMeta {
        final int code;
        final String state;

        SQLExceptionMeta(int code, String state) {
            this.code = code;
            this.state = state;
        }
    }

    /** 마지막 접속 실패의 SQL 에러코드 (없으면 -1). */
    public static int lastErrorCode() {
        SQLExceptionMeta m = metaOf(lastError);
        return (m == null) ? -1 : m.code;
    }

    /**
     * MariaDB 가 인식한 접속 계정을 {@code user@host} 형태로 돌려줍니다.
     * 예: {@code Access denied for user 'salzip'@'183.111.199.216'} → {@code salzip@183.111.199.216}
     */
    public static String lastErrorPrincipal() {
        if (lastError == null) {
            return null;
        }
        String msg = rootMessage(lastError);
        if (msg == null) {
            return null;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("for user '([^']*)'@'([^']*)'").matcher(msg);
        return m.find() ? m.group(1) + "@" + m.group(2) : null;
    }

    /**
     * 실패 원인을 에러코드로 해석해 사람이 읽을 조치 목록을 돌려줍니다.
     * SetupGuardFilter 가 안내 페이지에 표시합니다.
     */
    public static java.util.List<String> diagnose() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        SQLExceptionMeta meta = metaOf(lastError);
        if (meta == null) {
            return out;
        }
        switch (meta.code) {
            case 1045:
                out.add("DB 계정 또는 비밀번호가 맞지 않습니다. "
                        + "(또는 이 서버 IP 에 허용된 계정이 없습니다)");
                String principal = lastErrorPrincipal();
                if (principal != null) {
                    out.add("MariaDB 가 인식한 접속 계정: " + principal);
                    int at = principal.indexOf('@');
                    String host = at >= 0 ? principal.substring(at + 1) : "";
                    if (!host.isEmpty() && !"localhost".equals(host) && !"127.0.0.1".equals(host)) {
                        out.add("계정이 '" + host + "' 에서 접속한 것으로 보입니다. "
                                + "DB 와 웹서버가 같은 서버라면 db.url 의 호스트를 localhost 로 바꾸거나, "
                                + "호스팅 DB 관리 화면에서 이 호스트(또는 %)에 대한 권한을 확인하세요.");
                    }
                }
                out.add("호스팅 DB 관리 화면에서 비밀번호를 새로 설정한 뒤 "
                        + "복사-붙여넣기로 db.password 에 넣으세요. (앞뒤 공백·오타 주의)");
                out.add("비밀번호에 한글 등 비ASCII 문자가 있으면 db.password.charset=UTF-8 을 추가하세요.");
                break;
            case 1044:
                out.add("계정은 존재하지만 해당 DB 에 대한 권한이 없습니다. "
                        + "호스팅 DB 관리 화면에서 계정에 DB 권한을 부여하세요.");
                break;
            case 1049:
                out.add("DB 이름이 잘못되었습니다. db.url 의 /DB명 부분을 실제 DB 이름으로 바꾸세요.");
                break;
            case 1130:
                out.add("이 호스트에서의 접속이 허용되지 않았습니다. "
                        + "DB 계정에 접속 호스트(또는 %) 권한을 추가해야 합니다.");
                break;
            case 1698:
                out.add("root 계정이 unix_socket 인증으로 설정되어 있습니다. "
                        + "애플리케이션용 계정을 새로 만들어 사용하세요.");
                break;
            case 2002:
            case 2003:
            case 2005:
            case 2006:
                out.add("DB 서버에 연결할 수 없습니다. db.url 의 호스트/포트, DB 기동 상태, "
                        + "방화벽(3306) 허용 여부를 확인하세요.");
                break;
            case 2013:
            case 1156:
                out.add("접속이 중간에 끊겼습니다. 호스트 이름과 네트워크를 확인하세요.");
                break;
            default:
                if (meta.code > 0) {
                    out.add("SQLSTATE " + meta.state + " · 에러코드 " + meta.code
                            + " — 아래 원인 메시지를 참고하세요.");
                }
                break;
        }
        return out;
    }

    /** 예외 체인에서 가장 구체적인 메시지를 뽑습니다. */
    private static String rootMessage(Throwable t) {
        if (t == null) {
            return null;
        }
        Throwable cur = t;
        String msg = t.getMessage();
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
            if (cur.getMessage() != null && !cur.getMessage().trim().isEmpty()) {
                msg = cur.getMessage();
            }
        }
        return msg == null ? t.getClass().getSimpleName() : msg;
    }

    /**
     * DB 세션에 적용할 타임존 오프셋 문자열을 계산합니다.
     *
     * <p>{@code db.session.timezone} 이 설정되어 있으면 그 값을 그대로 사용하고
     * (예: {@code +09:00}), 없으면 JVM 기본 타임존의 현재 오프셋을 사용합니다.
     * 한국은 서머타임이 없어 연중 {@code +09:00} 입니다.</p>
     */
    static String sessionTimeZoneOffset() {
        String configured = prop("DB_SESSION_TIMEZONE", "db.session.timezone");
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        int offsetMs = tz.getOffset(System.currentTimeMillis());
        int totalMinutes = offsetMs / 60000;
        int hours = totalMinutes / 60;
        int minutes = Math.abs(totalMinutes % 60);
        char sign = hours < 0 ? '-' : '+';
        return String.format("%c%02d:%02d", sign, Math.abs(hours), minutes);
    }

    /**
     * 설정 파일을 찾아 읽습니다. 없으면 조용히 넘어갑니다.
     * (설정 누락은 {@link #configError()} 로 보고됩니다)
     */
    private static void loadProperties() {
        // 1) -Dimjangwang.config=/path/to/db.properties
        String explicit = System.getProperty("imjangwang.config");
        if (explicit != null && !explicit.trim().isEmpty()) {
            if (loadFrom(java.nio.file.Paths.get(explicit.trim()))) {
                configSource = explicit.trim();
                return;
            }
        }

        // 2) $CATALINA_BASE/conf/db.properties , conf/imjangwang.properties
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isEmpty()) {
            for (String name : new String[]{"db.properties", "imjangwang.properties"}) {
                java.nio.file.Path p = java.nio.file.Paths.get(catalinaBase, "conf", name);
                if (loadFrom(p)) {
                    configSource = p.toString();
                    return;
                }
            }
        }

        // 3) classpath (로컬 개발 전용 — WAR 에는 포함되지 않음)
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                PROPS.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                configSource = "classpath:db.properties";
            }
        } catch (Exception ignore) {
            // 파일이 없거나 깨져도 기동은 계속
        }
    }

    private static boolean loadFrom(java.nio.file.Path path) {
        try {
            if (path == null || !java.nio.file.Files.isReadable(path)) {
                return false;
            }
            try (InputStream in = java.nio.file.Files.newInputStream(path)) {
                PROPS.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
            return true;
        } catch (Exception e) {
            configError = path + " 를 읽을 수 없습니다: " + e.getMessage();
            return false;
        }
    }

    /** 환경변수/시스템 프로퍼티가 있으면 우선 사용, 없으면 파일 값. */
    public static String prop(String envKey, String fileKey) {
        String v = System.getenv(envKey);
        if (v == null || v.trim().isEmpty()) {
            v = System.getProperty(envKey);
        }
        if (v == null || v.trim().isEmpty()) {
            v = PROPS.getProperty(fileKey);
        }
        return v == null ? null : v.trim();
    }

    public static String get(String fileKey) {
        String v = PROPS.getProperty(fileKey);
        return v == null ? null : v.trim();
    }

    public static int intProp(String key, int def) {
        try {
            String v = PROPS.getProperty(key);
            return (v == null || v.trim().isEmpty()) ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static long longProp(String key, long def) {
        try {
            String v = PROPS.getProperty(key);
            return (v == null || v.trim().isEmpty()) ? def : Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            init();
        }
        if (dataSource == null) {
            throw new NotConfiguredException(configError == null
                    ? "DB 연결이 준비되지 않았습니다." : configError);
        }
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            // 일시적 장애일 수 있으므로 사유만 갱신하고 예외는 그대로 전달
            configError = rootMessage(e);
            throw e;
        }
    }

    /** 설정이 정상 로딩되어 커넥션 풀이 살아 있는지. */
    public static boolean isConfigured() {
        return dataSource != null;
    }

    /** 설정 누락/접속 실패 사유 (정상이면 null). */
    public static String configError() {
        return configError;
    }

    /** 어느 설정 파일을 읽었는지 (없으면 null). */
    public static String configSource() {
        return configSource;
    }

    /**
     * 설정이 없을 때 던지는 예외.
     * {@link SetupGuardFilter} 가 이 예외를 잡아 안내 페이지로 전환합니다.
     */
    public static class NotConfiguredException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public NotConfiguredException(String message) {
            super(message);
        }
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
        loaded = false;
    }

    // ---- 업로드 관련 편의 메서드 ----
    public static String uploadBaseDir() {
        String v = prop("UPLOAD_BASE_DIR", "upload.base.dir");
        return (v == null || v.isEmpty()) ? null : v;
    }

    public static String uploadUrlPrefix() {
        String v = get("upload.url.prefix");
        if (v == null || v.isEmpty()) {
            v = "/media";
        }
        if (!v.startsWith("/")) {
            v = "/" + v;
        }
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }

    public static long uploadMaxSize() {
        return longProp("upload.max.size", 15L * 1024 * 1024);
    }

    public static String[] allowedExtensions() {
        String v = get("upload.allow.ext");
        if (v == null || v.isEmpty()) {
            v = "jpg,jpeg,png,gif,webp,pdf";
        }
        String[] parts = v.toLowerCase().split(",");
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        return parts;
    }

    public static String siteBaseUrl() {
        String v = prop("SITE_BASE_URL", "site.base.url");
        if (v == null || v.isEmpty()) {
            v = "https://salzip.kr";
        }
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }

    public static int adminSessionTimeoutMinutes() {
        return intProp("admin.session.timeout", 30);
    }
}
