package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.Admin;
import kr.salzip.imjangwang.service.DocsService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 자료(jsTree) 공개/관리자 API.
 *
 * <ul>
 *   <li>{@code GET /api/docs/tree?mode=public|admin} — jsTree 중첩 JSON (전체 자료 + 폴더 트리)</li>
 *   <li>{@code GET /api/docs/list?mode=public|admin&folder={id}} — 폴더(하위 포함)의 자료 목록</li>
 *   <li>{@code GET /api/docs/doc?id={id}} — 공개 자료 1건 메타 (목록에서 클릭 시 본문 패널 표시용)</li>
 * </ul>
 *
 * <p>{@code mode=admin} 은 관리자 세션({@code loginAdmin})이 있어야 응답합니다.
 * 세션이 없으면 403 JSON ({@code {"error":"forbidden"}}) 을 돌려주어
 * 비공개 자료 내용이 노출되지 않도록 합니다.</p>
 */
@WebServlet(name = "DocsApiServlet", urlPatterns = {"/api/docs/tree", "/api/docs/list", "/api/docs/doc"})
public class DocsApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final DocsService docsService = new DocsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        boolean admin = "admin".equalsIgnoreCase(WebUtil.str(req, "mode", "public"));

        if (admin && !isAdmin(req)) {
            write(resp, 403, "{\"error\":\"forbidden\"}");
            return;
        }

        String uri = req.getRequestURI();

        if (uri.endsWith("/api/docs/doc")) {
            long docId = WebUtil.longParam(req, "id", 0L);
            String docJson = null;
            try {
                docJson = docId > 0L ? docsService.docJson(docId) : null;
            } catch (RuntimeException e) {
                docJson = null;
            }
            if (docJson == null) {
                write(resp, HttpServletResponse.SC_NOT_FOUND, "{\"error\":\"not_found\"}");
                return;
            }
            write(resp, HttpServletResponse.SC_OK, docJson);
            return;
        }

        String json;
        try {
            if (uri.endsWith("/api/docs/tree")) {
                json = docsService.treeJson(admin);
            } else {
                long folderId = WebUtil.longParam(req, "folder", 0L);
                json = docsService.docsJson(folderId, admin);
            }
        } catch (RuntimeException e) {
            // DB 미설정·오류 시에도 화면이 깨지지 않도록 빈 구조를 돌려줍니다.
            if (uri.endsWith("/api/docs/tree")) {
                json = "[{\"id\":\"0\",\"text\":\"전체 자료\",\"state\":{\"opened\":true},\"children\":[]}]";
            } else {
                json = "{\"folderId\":0,\"folderName\":\"전체 자료\",\"folderDesc\":\"\",\"total\":0,\"docs\":[]}";
            }
        }
        write(resp, HttpServletResponse.SC_OK, json);
    }

    private boolean isAdmin(HttpServletRequest req) {
        Object attr = req.getAttribute("loginAdmin");
        if (attr instanceof Admin) {
            return true;
        }
        HttpSession s = req.getSession(false);
        return s != null && s.getAttribute("loginAdmin") != null;
    }

    private void write(HttpServletResponse resp, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        resp.setStatus(status);
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentLength(bytes.length);
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("X-Robots-Tag", "noindex, nofollow");

        OutputStream os = resp.getOutputStream();
        os.write(bytes);
        os.flush();
    }
}
