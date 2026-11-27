package kr.salzip.imjangwang.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * DAO 공통 헬퍼 (java.sql.Timestamp ↔ LocalDateTime, null-safe 값 읽기).
 */
public final class DaoSupport {

    private DaoSupport() {
    }

    public static LocalDateTime dt(ResultSet rs, String col) throws SQLException {
        java.sql.Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toLocalDateTime();
    }

    public static String str(ResultSet rs, String col) throws SQLException {
        String v = rs.getString(col);
        return v == null ? "" : v;
    }

    public static Long nullableLong(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }

    public static int bool(ResultSet rs, String col) throws SQLException {
        return rs.getInt(col) == 1 ? 1 : 0;
    }

    /** LIKE 검색용 이스케이프 (% 와 _ 를 리터럴로). */
    public static String escapeLike(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** IN 절용 플레이스홀더 (?,?,?). */
    public static String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('?');
        }
        return sb.toString();
    }
}
