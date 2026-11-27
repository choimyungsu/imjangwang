package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * iw_admin 접근 객체. 비밀번호는 BCrypt 해시만 저장합니다.
 */
public class AdminDao {

    private static final String COLS =
            "a.admin_id, a.login_id, a.password_hash, a.admin_name, a.role, a.is_active, "
            + "a.fail_count, a.locked_until, a.last_login_at, a.created_at";

    private final Db.RowMapper<Admin> MAPPER = new Db.RowMapper<Admin>() {
        @Override
        public Admin map(ResultSet rs) throws SQLException {
            Admin a = new Admin();
            a.setAdminId(rs.getLong("admin_id"));
            a.setLoginId(rs.getString("login_id"));
            a.setPasswordHash(rs.getString("password_hash"));
            a.setAdminName(rs.getString("admin_name"));
            a.setRole(rs.getString("role"));
            a.setActive(rs.getInt("is_active") == 1);
            a.setFailCount(rs.getInt("fail_count"));
            a.setLockedUntil(DaoSupport.dt(rs, "locked_until"));
            a.setLastLoginAt(DaoSupport.dt(rs, "last_login_at"));
            a.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return a;
        }
    };

    public Admin findByLoginId(String loginId) {
        return Db.queryOne("SELECT " + COLS + " FROM iw_admin a WHERE a.login_id = ?", MAPPER, loginId);
    }

    public Admin findById(long id) {
        return Db.queryOne("SELECT " + COLS + " FROM iw_admin a WHERE a.admin_id = ?", MAPPER, id);
    }

    public List<Admin> findAll() {
        return Db.query("SELECT " + COLS + " FROM iw_admin a ORDER BY a.admin_id ASC", MAPPER);
    }

    public long insert(String loginId, String passwordHash, String adminName, String role) {
        return Db.insert("INSERT INTO iw_admin (login_id, password_hash, admin_name, role) VALUES (?,?,?,?)",
                loginId, passwordHash, adminName, role == null ? "ADMIN" : role);
    }

    public void updatePassword(long adminId, String passwordHash) {
        Db.update("UPDATE iw_admin SET password_hash = ?, fail_count = 0, locked_until = NULL WHERE admin_id = ?",
                passwordHash, adminId);
    }

    public void recordLoginSuccess(long adminId) {
        Db.update("UPDATE iw_admin SET last_login_at = NOW(), fail_count = 0, locked_until = NULL WHERE admin_id = ?",
                adminId);
    }

    /** 실패 횟수 증가, 임계치 도달 시 잠금. */
    public void recordLoginFailure(long adminId, int maxFail, int lockMinutes) {
        Db.update("UPDATE iw_admin SET fail_count = fail_count + 1 WHERE admin_id = ?", adminId);
        Long cnt = Db.queryOne("SELECT fail_count FROM iw_admin WHERE admin_id = ?",
                rs -> rs.getLong(1), adminId);
        if (cnt != null && cnt >= maxFail) {
            Db.update("UPDATE iw_admin SET locked_until = DATE_ADD(NOW(), INTERVAL ? MINUTE) WHERE admin_id = ?",
                    lockMinutes, adminId);
        }
    }

    public void unlock(long adminId) {
        Db.update("UPDATE iw_admin SET fail_count = 0, locked_until = NULL WHERE admin_id = ?", adminId);
    }

    public void setActive(long adminId, boolean active) {
        Db.update("UPDATE iw_admin SET is_active = ? WHERE admin_id = ?", active ? 1 : 0, adminId);
    }

    public long countAll() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_admin");
    }
}
