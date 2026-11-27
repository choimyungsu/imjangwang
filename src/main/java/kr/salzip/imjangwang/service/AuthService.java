package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.AdminDao;
import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.Admin;
import org.mindrot.jbcrypt.BCrypt;

/**
 * 관리자 인증 업무 로직. BCrypt 검증 + 로그인 실패 잠금.
 */
public class AuthService {

    /** 5회 실패 시 10분 잠금 */
    private static final int MAX_FAIL = 5;
    private static final int LOCK_MINUTES = 10;

    private final AdminDao adminDao = new AdminDao();
    private final AdminLogDao logDao = new AdminLogDao();

    public static class LoginResult {
        private final boolean success;
        private final String message;
        private final Admin admin;

        public LoginResult(boolean success, String message, Admin admin) {
            this.success = success;
            this.message = message;
            this.admin = admin;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public Admin getAdmin() {
            return admin;
        }
    }

    public LoginResult login(String loginId, String password, String ip) {
        if (loginId == null || loginId.trim().isEmpty() || password == null || password.isEmpty()) {
            return new LoginResult(false, "아이디와 비밀번호를 입력하세요.", null);
        }
        Admin admin = adminDao.findByLoginId(loginId.trim());
        if (admin == null) {
            return new LoginResult(false, "아이디 또는 비밀번호가 올바르지 않습니다.", null);
        }
        if (!admin.isActive()) {
            return new LoginResult(false, "사용 중지된 계정입니다. 관리자에게 문의하세요.", null);
        }
        if (admin.isLocked()) {
            return new LoginResult(false, "로그인 시도가 너무 많아 일시적으로 잠겼습니다. 잠시 후 다시 시도하세요.", null);
        }
        boolean ok;
        try {
            ok = BCrypt.checkpw(password, normalizeHash(admin.getPasswordHash()));
        } catch (IllegalArgumentException e) {
            ok = false;
        }
        if (!ok) {
            adminDao.recordLoginFailure(admin.getAdminId(), MAX_FAIL, LOCK_MINUTES);
            logDao.write(admin.getAdminId(), "LOGIN_FAIL", "ADMIN", admin.getAdminId(),
                    "로그인 실패: " + admin.getLoginId(), ip);
            return new LoginResult(false, "아이디 또는 비밀번호가 올바르지 않습니다.", null);
        }
        adminDao.recordLoginSuccess(admin.getAdminId());
        logDao.write(admin.getAdminId(), "LOGIN", "ADMIN", admin.getAdminId(),
                "로그인 성공: " + admin.getLoginId(), ip);
        admin.setFailCount(0);
        admin.setLockedUntil(null);
        return new LoginResult(true, "로그인 성공", admin);
    }

    public void logout(Admin admin, String ip) {
        if (admin != null) {
            logDao.write(admin.getAdminId(), "LOGOUT", "ADMIN", admin.getAdminId(),
                    "로그아웃: " + admin.getLoginId(), ip);
        }
    }

    public String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(10));
    }

    /**
     * jBCrypt 0.4 는 $2a$ 만 지원합니다. 다른 BCrypt 구현(Python bcrypt, PHP 등)이
     * 만든 $2b$ / $2y$ 해시는 salt revision 만 다른 동일 알고리즘이므로 $2a$ 로
     * 정규화해 검증합니다. (알고리즘·cost·salt 는 그대로 유지)
     */
    static String normalizeHash(String hash) {
        if (hash == null) {
            return null;
        }
        String h = hash.trim();
        if (h.startsWith("$2b$") || h.startsWith("$2y$") || h.startsWith("$2x$")) {
            return "$2a$" + h.substring(4);
        }
        return h;
    }

    public boolean changePassword(long adminId, String oldPassword, String newPassword) {
        Admin admin = adminDao.findById(adminId);
        if (admin == null) {
            return false;
        }
        if (!BCrypt.checkpw(oldPassword, admin.getPasswordHash())) {
            return false;
        }
        adminDao.updatePassword(adminId, hash(newPassword));
        return true;
    }
}
