package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.SiteConfigDao;
import kr.salzip.imjangwang.service.AuthService;
import kr.salzip.imjangwang.service.FileStorageService;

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
    private final AuthService authService = new AuthService();
    private final FileStorageService storage = new FileStorageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("pageTitle", "사이트 설정");
        req.setAttribute("config", configDao.loadAll());
        // 카카오 지도 키는 /admin/metro 화면에서 한 곳에서 관리합니다.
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
            // 카카오 지도 키는 /admin/metro 화면에서 한 곳에서 관리합니다.
            flash(req, "카카오 지도 API 키는 '전철노선 관리' 화면에서 관리합니다.");
            redirect(req, resp, "/admin/metro");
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
