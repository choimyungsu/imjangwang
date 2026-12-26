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
 * </pre>
 *
 * <p>비회원 열람 가능. 편집·트리 관리·HTML 업로드는 관리자 전용
 * ({@code /admin/docs}) 입니다.</p>
 */
@WebServlet(name = "DocsServlet", urlPatterns = {"/archive"})
public class DocsServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DocsService docsService = new DocsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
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

            req.setAttribute("pageTitle", doc.getTitle());
            req.setAttribute("pageDescription", doc.getSummaryOrBody());
            req.setAttribute("doc", doc);
            req.setAttribute("currentFolder", folder);
            req.setAttribute("crumbs", crumbs);
            req.setAttribute("tree", tree);
            req.setAttribute("flattenTree", flat);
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
        req.setAttribute("currentFolder", folder);
        req.setAttribute("docs", docs);
        req.setAttribute("totalDocs", docsService.countPublished());
        render(req, resp, "docs/index");
    }
}
