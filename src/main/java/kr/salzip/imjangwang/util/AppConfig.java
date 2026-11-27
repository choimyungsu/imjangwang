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
 * <p>설정 우선순위: 시스템 프로퍼티 &gt; 환경변수 &gt; classpath:db.properties</p>
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();
    private static HikariDataSource dataSource;
    private static boolean loaded = false;

    private AppConfig() {
    }

    public static synchronized void init() {
        if (loaded) {
            return;
        }
        loadProperties();

        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(prop("DB_URL", "db.url"));
        cfg.setUsername(prop("DB_USER", "db.user"));
        cfg.setPassword(prop("DB_PASSWORD", "db.password"));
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

        dataSource = new HikariDataSource(cfg);
        loaded = true;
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

    private static void loadProperties() {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                PROPS.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            throw new IllegalStateException("db.properties 를 읽을 수 없습니다.", e);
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
        return dataSource.getConnection();
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
            loaded = false;
        }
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
