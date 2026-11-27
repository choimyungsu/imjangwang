package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.controller.BaseServlet;
import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.util.AppConfig;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;

/**
 * 관리자 화면 공통 부모. 레이아웃 플래그·플래시 메시지를 주입합니다.
 */
public abstract class AdminBaseServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    protected Admin currentAdmin(HttpServletRequest req) {
        Admin a = (Admin) req.getAttribute("loginAdmin");
        if (a == null) {
            HttpSession s = req.getSession(false);
            a = s == null ? null : (Admin) s.getAttribute("loginAdmin");
        }
        return a;
    }

    protected long adminId(HttpServletRequest req) {
        Admin a = currentAdmin(req);
        return a == null ? 0L : a.getAdminId();
    }

    /** 관리자 뷰 렌더링 (공통 레이아웃 사용). */
    protected void adminRender(HttpServletRequest req, HttpServletResponse resp, String viewPath,
                               String activeMenu)
            throws ServletException, IOException {
        req.setAttribute("loginAdmin", currentAdmin(req));
        req.setAttribute("activeMenu", activeMenu);
        pullFlash(req);
        resp.setHeader("X-Robots-Tag", "noindex, nofollow");
        render(req, resp, "admin/" + viewPath);
    }

    private void pullFlash(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s == null) {
            return;
        }
        Object ok = s.getAttribute("flashMessage");
        Object err = s.getAttribute("flashError");
        if (ok != null) {
            req.setAttribute("flashMessage", ok);
            s.removeAttribute("flashMessage");
        }
        if (err != null) {
            req.setAttribute("flashError", err);
            s.removeAttribute("flashError");
        }
    }

    protected void flash(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute("flashMessage", message);
    }

    protected void flashError(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute("flashError", message);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path)
            throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected String str(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    protected boolean bool(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v != null && ("1".equals(v) || "on".equalsIgnoreCase(v) || "true".equalsIgnoreCase(v));
    }

    protected int intVal(HttpServletRequest req, String name, int def) {
        try {
            String v = req.getParameter(name);
            return (v == null || v.trim().isEmpty()) ? def : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    protected long longVal(HttpServletRequest req, String name, long def) {
        try {
            String v = req.getParameter(name);
            return (v == null || v.trim().isEmpty()) ? def : Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    protected String siteUrl(HttpServletRequest req) {
        return AppConfig.siteBaseUrl();
    }
}
