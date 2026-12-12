package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.Admin;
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
 * 전철노선보기 — 카카오 지도 기반 노선 시뮬레이터 화면.
 *
 * <ul>
 *   <li>{@code /network} — 노선도 화면</li>
 * </ul>
 *
 * <p>화면 원본은 {@code /WEB-INF/network/network-kakao.html} 에 두어
 * 주소로 직접 접근할 수 없게 하고(키가 주입된 결과만 노출),
 * 이 서블릿이 읽어서 <b>카카오 JavaScript 키만 치환</b>해 내려줍니다.</p>
 *
 * <p>키는 소스·WAR 에 넣지 않고 {@link NetworkConfig} 가 별도 파일
 * ({@code $CATALINA_BASE/conf/network.properties})에서 읽습니다.
 * 키가 없으면 화면 자체의 키 입력창이 대신 표시되므로 지도 이외의
 * 기능(노선 편집·시뮬레이션)은 그대로 동작합니다.</p>
 *
 * <p>이 화면은 Tailwind CDN·카카오 지도 SDK·구글 폰트를 쓰므로
 * 공통 CSP 로는 지도가 뜨지 않습니다. 이 경로에서만 허용 범위를 넓힌
 * CSP 를 덮어씁니다(다른 화면의 CSP 는 그대로 유지).</p>
 */
@WebServlet(name = "NetworkServlet", urlPatterns = {"/network"})
public class NetworkServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 화면 원본 (WEB-INF 아래 → 직접 URL 접근 불가). */
    private static final String TEMPLATE_PATH = "/WEB-INF/network/network-kakao.html";

    private static final String PH_KEY = "__IW_KAKAO_JS_KEY__";
    private static final String PH_CTX = "__IW_CTX__";
    /** 관리자 여부 + CSRF 토큰 등 지도 편집용 정보 (JSON 한 덩어리). */
    private static final String PH_ADMIN = "__IW_ADMIN_JSON__";

    /** 원본 HTML (한 번만 읽어 재사용). */
    private volatile String template;

    /**
     * 이 화면 전용 CSP.
     *
     * <p>카카오 지도 SDK 는 sdk.js 하나만 받아오는 것이 아니라
     * 지도 코어·타일·스타일을 <b>여러 CDN 에서 추가로</b> 내려받습니다
     * (dapi.kakao.com, *.kakao.com, *.kakaocdn.net, *.daumcdn.net, *.daum.net).
     * 이 호스트들을 script-src 에서 막으면 sdk.js 자체는 로드되어도
     * {@code kakao.maps.Map} 이 생성되지 않아 "지도 객체를 만들 수 없습니다" 가 됩니다.
     * 그래서 script/connect/frame 모두 카카오·다음 CDN 전체를 허용합니다.</p>
     */
    private static final String NETWORK_CSP =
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

        String out = html
                .replace(PH_CTX, ctx == null ? "" : ctx)
                .replace(PH_KEY, jsStringEscape(key))
                .replace(PH_ADMIN, adminPayload(req, ctx));

        byte[] bytes = out.getBytes(StandardCharsets.UTF_8);

        resp.setContentType("text/html; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentLength(bytes.length);
        // 키가 섞여 있어 CDN·프록시 캐시에 남기지 않습니다.
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setHeader("Content-Security-Policy", NETWORK_CSP);
        resp.setHeader("X-Robots-Tag", "noindex, nofollow");

        OutputStream os = resp.getOutputStream();
        os.write(bytes);
        os.flush();
    }

    /**
     * 지도 편집용 관리자 정보를 JSON 한 줄로 만듭니다.
     *
     * <p>{@code /network} 는 공개 화면이라 필터가 없습니다. 그래서 세션을 직접 보고
     * 관리자일 때만 편집 UI 를 켤 수 있도록 <b>관리자 여부와 CSRF 토큰</b>을
     * 화면에 심어 줍니다. 실제 저장은 {@code /admin/metro/map/*} 로 보내며,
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

        StringBuilder sb = new StringBuilder(160);
        sb.append('{');
        sb.append("\"isAdmin\":").append(admin != null).append(',');
        sb.append("\"base\":\"")
                .append(jsStringEscape((ctx == null ? "" : ctx) + "/admin/metro/map")).append("\",");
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

    /**
     * JS 문자열 리터럴(작은따옴표) 안에 안전하게 넣을 수 있도록 이스케이프합니다.
     * 키는 영숫자만 오지만, 설정 파일이 잘못된 경우를 대비해 방어합니다.
     */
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
                    // </script> 조기 종료 방지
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
