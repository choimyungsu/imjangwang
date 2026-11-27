package kr.salzip.imjangwang.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC 헬퍼. SQL 은 전부 DAO 안에서 PreparedStatement 로만 실행합니다.
 */
public final class Db {

    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private Db() {
    }

    public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        List<T> out = new ArrayList<T>();
        try (Connection con = AppConfig.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException(sql, e);
        }
        return out;
    }

    public static <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = query(sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    public static long queryLong(String sql, Object... params) {
        Long v = queryOne(sql, rs -> rs.getLong(1), params);
        return v == null ? 0L : v;
    }

    public static int update(String sql, Object... params) {
        try (Connection con = AppConfig.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(sql, e);
        }
    }

    /** INSERT 후 생성된 AUTO_INCREMENT 키 반환. */
    public static long insert(String sql, Object... params) {
        try (Connection con = AppConfig.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new DataAccessException(sql, e);
        }
    }

    /** 여러 건을 한 트랜잭션으로 실행. */
    public static void inTransaction(TxWork work) {
        try (Connection con = AppConfig.getConnection()) {
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                work.run(con);
                con.commit();
            } catch (Exception e) {
                con.rollback();
                throw (e instanceof RuntimeException) ? (RuntimeException) e : new DataAccessException("transaction", e);
            } finally {
                con.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            throw new DataAccessException("transaction", e);
        }
    }

    public interface TxWork {
        void run(Connection con) throws SQLException;
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    /** DB 오류를 감싸는 런타임 예외 (Servlet 에서 500 처리). */
    public static class DataAccessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public DataAccessException(String sql, Throwable cause) {
            super("DB 오류: " + shorten(sql), cause);
        }

        private static String shorten(String sql) {
            if (sql == null) {
                return "";
            }
            String s = sql.replaceAll("\\s+", " ").trim();
            return s.length() > 120 ? s.substring(0, 120) + "..." : s;
        }
    }
}
