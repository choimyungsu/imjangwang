package kr.salzip.imjangwang.filter;

import kr.salzip.imjangwang.util.AppConfig;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * DB 설정이 없거나 접속에 실패했을 때 500 대신 원인과 해결 방법을 보여주는 필터.
 *
 * <p>Cafe24 같은 공유 호스팅에서는 WAR 안에 DB 접속정보를 넣지 않고
 * 서버의 {@code conf/db.properties} 또는 환경변수로 주입합니다.
 * 설정이 빠진 채 배포되면 모든 페이지가 500 이 되어 원인을 알기 어렵기 때문에,
 * 이 필터가 503 + 안내 페이지를 대신 내려줍니다.</p>
 *
 * <p>정적 자원({@code /assets}, {@code /media}, {@code /favicon.ico})은
 * DB 와 무관하므로 그대로 통과시킵니다.</p>
 *
 * <p>운영 서버에서는 안내 페이지에 접속정보가 노출되지 않도록
 * 예외 메시지만 표시하고 사용자/비밀번호는 절대 출력하지 않습니다.</p>
 */
public class SetupGuardFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        if (!requiresDatabase(request)) {
            chain.doFilter(req, res);
            return;
        }

        // 설정이 아직 로딩되지 않았다면 여기서 한 번 시도합니다.
        if (!AppConfig.isConfigured()) {
            AppConfig.init();
        }

        if (!AppConfig.isConfigured()) {
            renderGuidance(request, response);
            return;
        }

        try {
            chain.doFilter(req, res);
        } catch (AppConfig.NotConfiguredException e) {
            // 풀이 닫혔거나 재기동 중 설정이 사라진 경우
            renderGuidance(request, response);
        } catch (RuntimeException e) {
            if (isDatabaseError(e)) {
                renderGuidance(request, response);
                return;
            }
            throw e;
        }
    }

    /** DB 가 필요 없는 요청인지. 정적 자원은 통과시킵니다. */
    private boolean requiresDatabase(HttpServletRequest request) {
        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        String path = (uri != null && uri.length() >= ctx.length()) ? uri.substring(ctx.length()) : uri;
        if (path == null || path.isEmpty()) {
            return true; // "/" 는 DB 를 씁니다
        }
        if (path.startsWith("/assets/") || path.startsWith("/media/")) {
            return false;
        }
        if ("/favicon.ico".equals(path) || "/robots.txt".equals(path)) {
            return false;
        }
        return true;
    }

    /**
     * 커넥션 획득 단계에서 발생한 예외인지 판별합니다.
     * (JSP/Servlet 로직 버그를 503 으로 감춰버리지 않도록 범위를 좁게 잡습니다)
     */
    private boolean isDatabaseError(Throwable t) {
        int depth = 0;
        Throwable cur = t;
        while (cur != null && depth++ < 12) {
            if (cur instanceof java.sql.SQLException) {
                return true;
            }
            String cn = cur.getClass().getName();
            if (cn.startsWith("java.sql.") || cn.startsWith("com.zaxxer.hikari.")
                    || cn.startsWith("org.mariadb.") || cn.startsWith("com.mysql.")) {
                return true;
            }
            cur = cur.getCause() == cur ? null : cur.getCause();
        }
        return false;
    }

    private void renderGuidance(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.reset();
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE); // 503
        response.setContentType("text/html; charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Retry-After", "60");
        response.setHeader("X-Imjangwang-Setup", "required");

        String ctx = request.getContextPath();
        String source = AppConfig.configSource();
        String error = AppConfig.configError();

        PrintWriter out = response.getWriter();
        out.print("<!DOCTYPE html>\n");
        out.print("<html lang=\"ko\">\n<head>\n");
        out.print("<meta charset=\"UTF-8\">\n");
        out.print("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");
        out.print("<meta name=\"robots\" content=\"noindex, nofollow\">\n");
        out.print("<title>임장왕 · 서버 설정이 필요합니다</title>\n");
        out.print("<style>");
        out.print("body{margin:0;background:#fff;color:#1a1a1a;"
                + "font-family:-apple-system,BlinkMacSystemFont,'Malgun Gothic','맑은 고딕',"
                + "'Apple SD Gothic Neo',sans-serif;line-height:1.65}");
        out.print(".box{max-width:720px;margin:0 auto;padding:56px 20px 72px}");
        out.print(".brand{font-size:13px;letter-spacing:.14em;color:#c0392b;font-weight:700;margin-bottom:10px}");
        out.print("h1{font-size:22px;margin:0 0 8px}");
        out.print(".lead{color:#666;font-size:14px;margin:0 0 26px}");
        out.print("h2{font-size:15px;margin:28px 0 10px;padding-top:18px;border-top:1px solid #eee}");
        out.print("ol,ul{margin:0;padding-left:20px;font-size:14px}");
        out.print("li{margin-bottom:8px}");
        out.print("code{background:#f5f5f5;border:1px solid #e6e6e6;border-radius:4px;"
                + "padding:1px 5px;font-family:Consolas,Menlo,monospace;font-size:12.5px;word-break:break-all}");
        out.print("pre{background:#fafafa;border:1px solid #e6e6e6;border-radius:6px;"
                + "padding:12px 14px;overflow:auto;font-size:12.5px;line-height:1.55}");
        out.print(".err{background:#fff6f5;border:1px solid #f2c9c4;border-radius:6px;"
                + "padding:12px 14px;font-size:13px;color:#a5342a;word-break:break-all}");
        out.print(".ok{color:#1f7a44}");
        out.print(".muted{color:#888;font-size:12.5px}");
        out.print("</style>\n</head>\n<body>\n<div class=\"box\">\n");

        out.print("<div class=\"brand\">임장왕 · SALZIP.KR</div>\n");
        out.print("<h1>서버 설정이 필요합니다</h1>\n");
        out.print("<p class=\"lead\">프로그램은 정상적으로 배포되었지만 "
                + "DB 접속 정보를 찾지 못해 페이지를 만들 수 없습니다. "
                + "WAR 파일 안에는 접속 정보가 들어 있지 않으므로 서버에 직접 넣어 주세요.</p>\n");

        out.print("<div class=\"err\">원인: ");
        out.print(escape(error == null || error.isEmpty()
                ? "DB 접속 정보(db.url)를 찾지 못했습니다." : error));
        out.print("</div>\n");

        // 에러코드 기반 진단 (1045 Access denied 등)
        java.util.List<String> hints = AppConfig.diagnose();
        int code = AppConfig.lastErrorCode();
        if (!hints.isEmpty()) {
            out.print("<h2>이 오류의 원인");
            if (code > 0) {
                out.print(" <span class=\"muted\">(에러코드 " + code + ")</span>");
            }
            out.print("</h2>\n<ul class=\"hint\">\n");
            for (int i = 0; i < hints.size(); i++) {
                out.print("<li>" + escape(hints.get(i)) + "</li>\n");
            }
            out.print("</ul>\n");
        }

        out.print("<p class=\"muted\" style=\"margin-top:10px\">읽은 설정 파일: ");
        out.print(source == null ? "없음" : "<code>" + escape(source) + "</code>");
        out.print("</p>\n");

        out.print("<h2>해결 방법 (한 가지만 하면 됩니다)</h2>\n");
        out.print("<ol>\n");
        out.print("<li><b>권장</b> — 톰캣 설정 폴더에 파일을 만듭니다.<br>"
                + "<code>$CATALINA_BASE/conf/db.properties</code>");
        out.print("<pre>db.url=jdbc:mariadb://localhost:3306/DB명?useUnicode=true&amp;characterEncoding=UTF-8\n"
                + "db.user=DB계정\n"
                + "db.password=DB비밀번호\n"
                + "db.driver=org.mariadb.jdbc.Driver\n"
                + "upload.base.dir=\n"
                + "upload.url.prefix=/media\n"
                + "site.base.url=https://salzip.kr</pre>");
        out.print("<b><code>upload.base.dir</code> 은 비워 두는 것을 권장합니다.</b> "
                + "비우면 <code>$CATALINA_BASE/imjangwang-upload</code> 를 자동으로 만들고 사용합니다. "
                + "직접 지정할 때는 <b>실제로 존재하는 폴더</b>여야 하며, "
                + "서버마다 경로가 다르므로 남의 예시 경로를 그대로 쓰면 "
                + "&quot;업로드 디렉터리를 만들 수 없습니다&quot; 오류가 납니다.</li>\n");
        out.print("<li>JVM 옵션으로 지정:<br>"
                + "<code>-Dimjangwang.config=/경로/db.properties</code></li>\n");
        out.print("<li>환경변수로 지정:<br>"
                + "<code>DB_URL</code>, <code>DB_USER</code>, <code>DB_PASSWORD</code> "
                + "(<code>db.driver</code> 는 <code>DB_DRIVER</code>)</li>\n");
        out.print("</ol>\n");
        out.print("<p class=\"muted\">설정을 넣지 않은 상태에서는 이 안내 페이지만 표시되고 "
                + "다른 페이지는 열리지 않습니다. "
                + "설정이 정상이면 이 페이지는 자동으로 사라집니다.</p>\n");

        out.print("<h2>파일 이름 확인</h2>\n");
        out.print("<p class=\"muted\">이 WAR 는 <code>ROOT.war</code> 로 빌드되어 "
                + "<code>https://salzip.kr/</code> 로 바로 연결됩니다. "
                + "직접 이름을 바꾸지 말고 <code>mvn clean package</code> 결과물을 그대로 올려 주세요. "
                + "현재 접속 경로: <code>" + escape(ctx.isEmpty() ? "/" : ctx) + "</code></p>\n");

        out.print("<p class=\"muted\" style=\"margin-top:26px\">"
                + "HTTP 503 · 관리자라면 <code>conf/db.properties</code> 를 확인한 뒤 재시작하세요.</p>\n");
        out.print("</div>\n</body>\n</html>\n");
        out.flush();
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    @Override
    public void destroy() {
        // no-op
    }
}
