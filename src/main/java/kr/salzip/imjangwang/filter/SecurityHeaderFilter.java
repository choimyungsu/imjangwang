package kr.salzip.imjangwang.filter;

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
 * 보안 응답 헤더. 관리자 영역은 검색엔진 비노출(noindex) 헤더를 추가합니다.
 */
public class SecurityHeaderFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        response.setHeader("Permissions-Policy", "geolocation=(), microphone=(), camera=()");

        String ctx = request.getContextPath();
        String path = request.getRequestURI().substring(ctx.length());
        if (path.startsWith("/admin")) {
            response.setHeader("X-Robots-Tag", "noindex, nofollow, noarchive");
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        }
        // 정적 에셋(css/js)은 JSP 가 ?v=버전 을 붙여 요청하므로 URL 단위로 길게 캐시해도 안전합니다.
        // (버전은 애플리케이션 기동 시각 — WAR 재배포 = 재기동 = URL 변경)
        if (path.startsWith("/assets/")) {
            response.setHeader("Cache-Control", "public, max-age=604800");
        }

        // CSP: 자체 리소스 + YouTube 임베드 + CDN 폰트만 허용
        String csp = "default-src 'self'; "
                + "img-src 'self' data: https:; "
                + "script-src 'self' 'unsafe-inline' https://www.youtube.com https://www.youtube-nocookie.com; "
                + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; "
                + "font-src 'self' data: https://fonts.gstatic.com; "
                + "frame-src 'self' https://www.youtube.com https://www.youtube-nocookie.com; "
                + "connect-src 'self'; "
                + "object-src 'none'; "
                + "base-uri 'self'; "
                + "form-action 'self'";
        response.setHeader("Content-Security-Policy", csp);

        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
        // no-op
    }
}
