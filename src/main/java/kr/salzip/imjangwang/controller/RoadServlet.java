package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.model.Road;
import kr.salzip.imjangwang.service.RoadService;
import kr.salzip.imjangwang.util.CsrfUtil;
import kr.salzip.imjangwang.util.NetworkConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 도로보기 — 카카오 지도 기반 도로(공사 노선) 화면.
 *
 * <ul>
 *   <li>{@code /road}      — 도로 지도 (사용자: 보기 / 관리자: 그리기·편집)</li>
 *   <li>{@code /road/{id}} — 특정 도로만 보기</li>
 * </ul>
 *
 * <p>화면 원본은 {@code /WEB-INF/network/road-kakao.html} 에 두어 주소로 직접
 * 접근할 수 없게 하고(키가 주입된 결과만 노출), 이 서블릿이 읽어서
 * <b>카카오 JavaScript 키</b>와 <b>관리자 정보</b>만 치환해 내려줍니다.</p>
 */
@WebServlet(name = "RoadServlet", urlPatterns = {"/road", "/road/*"})
public class RoadServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 화면 원본 (WEB-INF 아래 → 직접 URL 접근 불가). */
    private static final String TEMPLATE_PATH = "/WEB-INF/network/road-kakao.html";

    private static final String PH_KEY = "__IW_KAKAO_JS_KEY__";
    private static final String PH_CTX = "__IW_CTX__";
    private static final String PH_ADMIN = "__IW_ADMIN_JSON__";
    private static final String PH_FOCUS = "__IW_FOCUS_ROAD__";

    private volatile String template;

    private final RoadService roadService = new RoadService();

    /**
     * 이 화면 전용 CSP — 카카오 지도 SDK 는 여러 CDN 을 추가로 내려받으므로
     * 전철노선 화면(/network)과 같은 범위를 허용합니다.
     */
    private static final String ROAD_CSP =
            "default-src 'self'; "
            + "script-src 'self' 'unsafe-inline' 'unsafe-eval' "
            +   "https://cdn.tailwindcss.com "
            +   "https://dapi.kakao.com https://*.kakao.com https://*.kakaocdn.net "
            +   "https://t1.daumcdn.net https://*.daumcdn.net https://*.daum.net; "
            + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com "
            +   "https://*.kakao.com https://*.daumcdn.net; "
            + "font-src 'self' data: https://fonts.gstatic.com https://*.daumcdn.net; "
            + "img-src 'self' data: blob: https:; "
            + "connect-src 'self' https://dapi.kakao.com "
            +   "https://*.kakao.com https://*.kakaocdn.net "
            +   "https://*.daumcdn.net https://*.daum.net; "
            + "frame-src 'self' https://*.kakao.com https://*.daum.net https://*.daumcdn.net; "
            + "worker-src 'self' blob:; "
            + "object-src 'none'; "
            + "base-uri 'self'; "
            + "form-action 'self'";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String html = template();
        if (html == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String ctx = req.getContextPath();
        String key = NetworkConfig.kakaoJsKey();

        /* /road/{id} → 그 도로만 보이도록 초기 포커스를 넘깁니다. */
        long focusId = 0L;
        String pathInfo = req.getPathInfo();
        if (pathInfo != null && pathInfo.length() > 1) {
            try {
                focusId = Long.parseLong(pathInfo.substring(1).replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignore) {
                focusId = 0L;
            }
        }
        if (focusId > 0L) {
            // 존재하지 않거나 비공개인 도로는 포커스하지 않습니다.
            Road r = roadService.findPublic(focusId);
            if (r == null) {
                focusId = 0L;
            }
        }

        String out = html
                .replace(PH_CTX, ctx == null ? "" : ctx)
                .replace(PH_KEY, jsStringEscape(key))
                .replace(PH_FOCUS, String.valueOf(focusId))
                .replace(PH_ADMIN, adminPayload(req, ctx));

        byte[] bytes = out.getBytes(StandardCharsets.UTF_8);

        resp.setContentType("text/html; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentLength(bytes.length);
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setHeader("Content-Security-Policy", ROAD_CSP);
        resp.setHeader("X-Robots-Tag", "noindex, nofollow");

        OutputStream os = resp.getOutputStream();
        os.write(bytes);
        os.flush();
    }

    /**
     * 지도 편집용 관리자 정보를 JSON 한 줄로 만듭니다.
     *
     * <p>{@code /road} 는 공개 화면이라 필터가 없습니다. 세션을 직접 보고
     * 관리자일 때만 편집 UI 를 켤 수 있도록 <b>관리자 여부와 CSRF 토큰</b>을
     * 심어 줍니다. 실제 저장은 {@code /admin/road/map/*} 로 보내며,
     * 그 경로는 AdminAuthFilter·CsrfFilter 가 다시 검증합니다.</p>
     */
    private static String adminPayload(HttpServletRequest req, String ctx) {
        Admin admin = null;
        try {
            HttpSession session = req.getSession(false);
            if (session != null) {
                Object v = session.getAttribute("loginAdmin");
                if (v instanceof Admin) {
                    admin = (Admin) v;
                }
            }
        } catch (RuntimeException ignore) {
            // 세션이 없으면 비로그인으로 처리
        }

        StringBuilder sb = new StringBuilder(200);
        sb.append('{');
        sb.append("\"isAdmin\":").append(admin != null).append(',');
        sb.append("\"base\":\"")
                .append(jsStringEscape((ctx == null ? "" : ctx) + "/admin/road/map")).append("\",");
        sb.append("\"upload\":\"")
                .append(jsStringEscape((ctx == null ? "" : ctx) + "/admin/road/photo/upload")).append("\",");
        sb.append("\"csrf\":\"")
                .append(admin == null ? "" : jsStringEscape(CsrfUtil.token(req))).append("\",");
        sb.append("\"name\":\"")
                .append(admin == null ? "" : jsStringEscape(admin.getAdminName() == null
                        ? admin.getLoginId() : admin.getAdminName()))
                .append("\"");
        sb.append('}');
        return sb.toString();
    }

    /** 원본 HTML 을 지연 로딩합니다. */
    private String template() throws IOException {
        String cached = template;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (template != null) {
                return template;
            }
            InputStream in = getServletContext().getResourceAsStream(TEMPLATE_PATH);
            if (in == null) {
                return null;
            }
            try {
                ByteArrayOutputStream buf = new ByteArrayOutputStream(160 * 1024);
                byte[] chunk = new byte[8192];
                int n;
                while ((n = in.read(chunk)) != -1) {
                    buf.write(chunk, 0, n);
                }
                template = new String(buf.toByteArray(), StandardCharsets.UTF_8);
            } finally {
                try {
                    in.close();
                } catch (IOException ignore) {
                    // no-op
                }
            }
            return template;
        }
    }

    /** JS 문자열 리터럴(작은따옴표) 안에 안전하게 넣을 수 있도록 이스케이프합니다. */
    private static String jsStringEscape(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\'':
                    sb.append("\\'");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '<':
                    sb.append("\\u003C");
                    break;
                case '>':
                    sb.append("\\u003E");
                    break;
                case '&':
                    sb.append("\\u0026");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }
}
