package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.service.AuthService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;

/**
 * 관리자 로그인 / 로그아웃.
 * /admin/login (GET 폼, POST 인증), /admin/logout
 */
@WebServlet(name = "AdminLoginServlet", urlPatterns = {"/admin/login", "/admin/logout"})
public class AdminLoginServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (req.getServletPath().endsWith("/logout")) {
            doLogout(req, resp);
            return;
        }
        // 이미 로그인 상태면 대시보드로
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("loginAdmin") != null) {
            redirect(req, resp, "/admin/dashboard");
            return;
        }
        req.setAttribute("required", "1".equals(req.getParameter("required")));
        req.setAttribute("pageTitle", "관리자 로그인");
        req.setAttribute("loginId", "");
        render(req, resp, "admin/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String loginId = str(req, "loginId");
        String password = req.getParameter("password");
        String ip = WebUtil.clientIp(req);

        AuthService.LoginResult result = authService.login(loginId, password, ip);
        if (!result.isSuccess()) {
            req.setAttribute("pageTitle", "관리자 로그인");
            req.setAttribute("errorMessage", result.getMessage());
            req.setAttribute("loginId", loginId);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            render(req, resp, "admin/login");
            return;
        }

        // 세션 고정 공격 방지: 기존 세션 무효화 후 신규 발급
        HttpSession old = req.getSession(false);
        String redirectTo = null;
        if (old != null) {
            Object saved = old.getAttribute("loginRedirect");
            if (saved instanceof String) {
                redirectTo = (String) saved;
            }
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setMaxInactiveInterval(60 * 30);
        Admin admin = result.getAdmin();
        // 세션에는 필요한 최소 정보만 저장
        Admin safe = new Admin();
        safe.setAdminId(admin.getAdminId());
        safe.setLoginId(admin.getLoginId());
        safe.setAdminName(admin.getAdminName());
        safe.setRole(admin.getRole());
        session.setAttribute("loginAdmin", safe);

        if (redirectTo != null && redirectTo.contains("/admin/") && !redirectTo.contains("/admin/login")) {
            resp.sendRedirect(redirectTo);
        } else {
            redirect(req, resp, "/admin/dashboard");
        }
    }

    private void doLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object a = session.getAttribute("loginAdmin");
            if (a instanceof Admin) {
                authService.logout((Admin) a, WebUtil.clientIp(req));
            }
            session.invalidate();
        }
        redirect(req, resp, "/admin/login");
    }
}
