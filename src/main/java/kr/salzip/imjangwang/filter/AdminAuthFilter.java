package kr.salzip.imjangwang.filter;

import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 관리자 인증 필터. /admin/* 에서 세션 관리자 여부를 확인합니다.
 * 로그인/로그아웃/정적자원은 통과시킵니다.
 */
public class AdminAuthFilter implements Filter {

    private static final List<String> PUBLIC_PATHS = Arrays.asList(
            "/admin/login", "/admin/logout", "/admin/login.do"
    );

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.substring(ctx.length());

        // 정적 자원 및 로그인 화면은 통과
        if (path.startsWith("/assets/") || path.startsWith("/upload/") || path.startsWith("/media/")
                || PUBLIC_PATHS.contains(path)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        Admin admin = session == null ? null : (Admin) session.getAttribute("loginAdmin");

        if (admin == null) {
            if ("GET".equalsIgnoreCase(request.getMethod())) {
                String target = request.getRequestURI();
                String qs = request.getQueryString();
                if (qs != null) {
                    target = target + "?" + qs;
                }
                session = request.getSession(true);
                session.setAttribute("loginRedirect", target);
            }
            response.sendRedirect(ctx + "/admin/login?required=1");
            return;
        }

        // 세션 타임아웃 갱신
        session.setAttribute("lastAccess", Long.valueOf(System.currentTimeMillis()));
        request.setAttribute("loginAdmin", admin);
        request.setAttribute("clientIp", WebUtil.clientIp(request));
        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
        // no-op
    }
}
