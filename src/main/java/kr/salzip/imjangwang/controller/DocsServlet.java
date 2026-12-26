package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.Doc;
import kr.salzip.imjangwang.model.DocFolder;
import kr.salzip.imjangwang.service.DocsService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * 자료 (Docs) — 공개 화면.
 *
 * <pre>
 * GET /archive                좌측 20% 폴더 트리 + 우측 80% 자료 목록
 * GET /archive?folder={id}    해당 폴더(하위 포함)의 자료 목록
 * GET /archive?doc={id}       자료 1건 보기 (HTML 본문 렌더링)
 * GET /archive/frame?doc={id} 자료 HTML 원문(iframe 격리 렌더링용)
 * </pre>
 *
 * <p>자료 HTML 은 업로드한 문서의 {@code <style>} 은 유지하므로 사이트 CSS 와
 * 섞이지 않도록 {@code /archive?doc=} 화면에서 iframe 으로 격리해 표시합니다.</p>
 *
 * <p>비회원 열람 가능. 편집·트리 관리·HTML 업로드는 관리자 전용
 * ({@code /admin/docs}) 입니다.</p>
 */
@WebServlet(name = "DocsServlet", urlPatterns = {"/archive", "/archive/frame"})
public class DocsServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 문서에 <style> 이 없을 때(과거 저장분·단순 조각) 사용할 기본 타이포그래피. */
    private static final String BASE_CSS =
            "html{-webkit-text-size-adjust:100%}"
            + "body{margin:0;padding:22px 24px;font-family:'Pretendard','Apple SD Gothic Neo',"
            + "'Malgun Gothic','Noto Sans KR',system-ui,sans-serif;font-size:15.5px;line-height:1.78;"
            + "color:#2f3540;word-break:keep-all;overflow-wrap:break-word}"
            + "img{max-width:100%;height:auto}"
            + "table{width:100%;border-collapse:collapse;margin:16px 0;font-size:14px}"
            + "th,td{border:1px solid #e3e5e9;padding:9px 11px;text-align:left}"
            + "th{background:#f7f7f5}"
            + "a{color:#1d4ed8}";

    private final DocsService docsService = new DocsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (req.getRequestURI().endsWith("/archive/frame")) {
            frame(req, resp);
            return;
        }

        long docId = WebUtil.longParam(req, "doc", 0L);
        long folderId = WebUtil.longParam(req, "folder", 0L);

        List<DocFolder> tree = docsService.publicTree();
        List<DocFolder> flat = docsService.flattenPublicTree();

        if (docId > 0L) {
            Doc doc = docsService.findPublished(docId);
            if (doc == null) {
                notFound(req, resp);
                return;
            }
            docsService.increaseView(docId);

            DocFolder folder = doc.getFolderId() == null ? null
                    : docsService.findFolder(doc.getFolderId());
            List<DocFolder> crumbs = folder == null ? null : docsService.ancestors(folder);

            // 오른쪽 영역: 목록 패널(이 폴더의 자료 목록) + 본문 패널(선택한 자료)
            List<Doc> docs = folder == null ? docsService.publishedDocs()
                    : docsService.publishedDocsInFolder(folder.getFolderId());

            req.setAttribute("pageTitle", doc.getTitle());
            req.setAttribute("pageDescription", doc.getSummaryOrBody());
            req.setAttribute("doc", doc);
            req.setAttribute("currentFolder", folder);
            req.setAttribute("docs", docs);
            req.setAttribute("crumbs", crumbs);
            req.setAttribute("tree", tree);
            req.setAttribute("flattenTree", flat);
            req.setAttribute("docsTreeJson", docsService.treeJson(false));
            req.setAttribute("totalDocs", docsService.countPublished());
            render(req, resp, "docs/index");
            return;
        }

        DocFolder folder = folderId > 0L ? docsService.findFolder(folderId) : null;
        if (folder != null && !folder.isActive()) {
            folder = null;
        }
        List<Doc> docs = folder == null ? docsService.publishedDocs()
                : docsService.publishedDocsInFolder(folderId);

        req.setAttribute("pageTitle", "자료");
        req.setAttribute("pageDescription", "임장왕 자료실 — 개발 관련 문서·지침·자료를 폴더별로 정리한 아카이브.");
        req.setAttribute("tree", tree);
        req.setAttribute("flattenTree", flat);
        req.setAttribute("docsTreeJson", docsService.treeJson(false));
        req.setAttribute("currentFolder", folder);
        req.setAttribute("docs", docs);
        req.setAttribute("totalDocs", docsService.countPublished());
        render(req, resp, "docs/index");
    }

    /**
     * 자료 HTML 본문을 <b>독립 문서</b>로 응답합니다 (iframe 렌더링 전용).
     * 저장 시 HtmlSanitizer.cleanDoc 로 정리된 값이며, 여기서는 그대로 내려줍니다.
     */
    private void frame(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long docId = WebUtil.longParam(req, "doc", 0L);
        Doc doc = docId > 0L ? docsService.findPublished(docId) : null;

        resp.setContentType("text/html; charset=UTF-8");
        resp.setHeader("Cache-Control", "private, max-age=60");

        if (doc == null) {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            resp.getWriter().write("<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"utf-8\">"
                    + "<title>자료 없음</title></head><body style=\"font-family:sans-serif;padding:24px\">"
                    + "<p>자료를 찾을 수 없습니다.</p></body></html>");
            return;
        }

        String html = doc.getHtmlBody();
        resp.getWriter().write(wrapIfFragment(html));
    }

    /** 완결된 HTML 문서가 아니면(과거 저장분·조각) 기본 스타일을 입혀 감쌉니다. */
    private String wrapIfFragment(String html) {
        String h = html == null ? "" : html;
        if (h.toLowerCase().contains("<html")) {
            return h;
        }
        return "<!DOCTYPE html>\n<html lang=\"ko\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<style>" + BASE_CSS + "</style>\n</head>\n<body>\n" + h + "\n</body>\n</html>";
    }
}
