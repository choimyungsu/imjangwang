package kr.salzip.imjangwang.filter;

import kr.salzip.imjangwang.util.CsrfUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * CSRF 방어. 관리자 영역의 상태 변경 요청(POST/PUT/DELETE/PATCH)에
 * 세션 토큰과 요청 파라미터/헤더 토큰이 일치하는지 검사합니다.
 *
 * <p>로그인 화면(POST /admin/login)은 토큰 발급 전이므로 예외 처리하되,
 * 세션이 이미 있으면 검증합니다.</p>
 */
public class CsrfFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String method = request.getMethod();
        boolean stateChanging = !("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method));

        if (!stateChanging) {
            chain.doFilter(req, res);
            return;
        }

        String ctx = request.getContextPath();
        String path = request.getRequestURI().substring(ctx.length());

        // 최초 로그인 POST 는 CSRF 토큰이 아직 없을 수 있음
        if ("/admin/login".equals(path)) {
            chain.doFilter(req, res);
            return;
        }

        // 멀티파트는 파라미터 파싱 전에 헤더 토큰을 우선 확인
        String token = request.getHeader("X-CSRF-Token");
        if (token == null || token.isEmpty()) {
            token = request.getParameter("_csrf");
        }

        if (!CsrfUtil.isValid(request, token)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("text/html; charset=UTF-8");
            response.getWriter().write(
                    "<!doctype html><html lang=\"ko\"><meta charset=\"utf-8\">"
                            + "<title>요청 거부</title>"
                            + "<div style=\"font-family:system-ui;padding:40px;max-width:600px;margin:0 auto\">"
                            + "<h1 style=\"color:#b91c1c\">보안 토큰이 유효하지 않습니다</h1>"
                            + "<p>페이지를 새로고침한 뒤 다시 시도해 주세요. (CSRF 보호)</p>"
                            + "<p><a href=\"" + ctx + "/admin/dashboard\">대시보드로 이동</a></p></div></html>");
            return;
        }

        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
        // no-op
    }
}
