package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.SiteConfigDao;
import kr.salzip.imjangwang.service.AuthService;
import kr.salzip.imjangwang.service.FileStorageService;
import kr.salzip.imjangwang.util.NetworkConfig;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 사이트 설정 + 관리자 비밀번호 변경.
 * GET  /admin/settings
 * POST /admin/settings/config
 * POST /admin/settings/password
 */
@WebServlet(name = "AdminSettingsServlet", urlPatterns = {"/admin/settings", "/admin/settings/*"})
public class AdminSettingsServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final SiteConfigDao configDao = new SiteConfigDao();
    private final kr.salzip.imjangwang.dao.AdminLogDao logDao = new kr.salzip.imjangwang.dao.AdminLogDao();
    private final AuthService authService = new AuthService();
    private final FileStorageService storage = new FileStorageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("pageTitle", "사이트 설정");
        req.setAttribute("config", configDao.loadAll());
        // 카카오 지도 키 (관리자 화면에서 저장)
        req.setAttribute("kakaoKey", NetworkConfig.kakaoJsKey());
        req.setAttribute("kakaoKeySource", NetworkConfig.configSource());
        // 업로드 경로가 실제로 쓸 수 있는 상태인지 화면에서 바로 보이게 합니다.
        req.setAttribute("uploadDir", storage.describeBaseDir());
        try {
            storage.ensureWritable();
            req.setAttribute("uploadDirOk", Boolean.TRUE);
            req.setAttribute("uploadDirError", null);
        } catch (IOException e) {
            req.setAttribute("uploadDirOk", Boolean.FALSE);
            req.setAttribute("uploadDirError", e.getMessage());
        }
        adminRender(req, resp, "settings", "settings");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path != null && path.contains("password")) {
            changePassword(req, resp);
            return;
        }
        if (path != null && path.contains("kakao")) {
            saveKakaoKey(req, resp);
            return;
        }

        Map<String, String> values = new LinkedHashMap<String, String>();
        values.put("site.name", str(req, "siteName"));
        values.put("site.tagline", str(req, "siteTagline"));
        values.put("site.description", str(req, "siteDescription"));
        values.put("site.logo", str(req, "siteLogo"));
        values.put("site.youtube.channel", str(req, "youtubeChannel"));
        values.put("site.cafe.url", str(req, "cafeUrl"));
        values.put("site.footer.text", str(req, "footerText"));
        configDao.putAll(values);
        flash(req, "설정이 저장되었습니다.");
        redirect(req, resp, "/admin/settings");
    }

    /**
     * 카카오 지도 JavaScript 키 저장.
     *
     * <p>빈 값으로 저장하면 키를 지웁니다(지도 대신 키 입력창이 표시됩니다).
     * 값은 WAR·소스에 남기지 않고 DB(iw_site_config)에만 저장합니다.</p>
     */
    private void saveKakaoKey(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String mode = str(req, "mode");
        String key = str(req, "kakaoKey");

        if ("clear".equals(mode)) {
            NetworkConfig.saveKakaoJsKey("");
            logDao.write(adminId(req), "UPDATE", "CONFIG", null, "카카오 지도 키 삭제",
                    WebUtil.clientIp(req));
            flash(req, "카카오 지도 키를 삭제했습니다. 화면에서 키 입력창이 표시됩니다.");
            redirect(req, resp, "/admin/settings");
            return;
        }

        key = key.trim();
        if (key.isEmpty()) {
            flashError(req, "카카오 JavaScript 키를 입력하세요.");
            redirect(req, resp, "/admin/settings");
            return;
        }
        if (key.length() < 20) {
            flashError(req, "키가 너무 짧습니다. 카카오 Developers 의 JavaScript 키 전체(32자)를 붙여넣으세요.");
            redirect(req, resp, "/admin/settings");
            return;
        }
        // 키는 영숫자만 쓰는 것이 정상이므로 오타 신고를 미리 걸러 줍니다.
        if (!key.matches("^[A-Za-z0-9_-]{20,80}$")) {
            flashError(req, "키 형식이 올바르지 않습니다. 영문·숫자만 있는 JavaScript 키를 입력하세요.");
            redirect(req, resp, "/admin/settings");
            return;
        }

        NetworkConfig.saveKakaoJsKey(key);
        logDao.write(adminId(req), "UPDATE", "CONFIG", null, "카카오 지도 키 변경",
                WebUtil.clientIp(req));
        flash(req, "카카오 지도 키가 저장되었습니다. 전철노선보기 화면에 바로 반영됩니다.");
        redirect(req, resp, "/admin/settings");
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String oldPw = req.getParameter("oldPassword");
        String newPw = req.getParameter("newPassword");
        String confirmPw = req.getParameter("confirmPassword");

        if (newPw == null || newPw.length() < 8) {
            flashError(req, "새 비밀번호는 8자 이상이어야 합니다.");
            redirect(req, resp, "/admin/settings");
            return;
        }
        if (!newPw.equals(confirmPw)) {
            flashError(req, "새 비밀번호 확인이 일치하지 않습니다.");
            redirect(req, resp, "/admin/settings");
            return;
        }
        if (!authService.changePassword(adminId(req), oldPw, newPw)) {
            flashError(req, "현재 비밀번호가 올바르지 않습니다.");
            redirect(req, resp, "/admin/settings");
            return;
        }
        flash(req, "비밀번호가 변경되었습니다. 다시 로그인해 주세요.");
        req.getSession().invalidate();
        redirect(req, resp, "/admin/login");
    }
}
