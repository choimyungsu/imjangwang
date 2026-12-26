package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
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
 * 자료 관리 (관리자 전용).
 *
 * <pre>
 * GET  /admin/docs                    목록 (좌: 폴더 트리 / 우: 자료 목록)
 * GET  /admin/docs/folder?id=         폴더 신규/수정 폼
 * POST /admin/docs/folder/save        폴더 저장 (신규/수정)
 * POST /admin/docs/folder/delete      폴더 삭제 (하위 포함, 소프트)
 * GET  /admin/docs/new?folderId=      자료 신규 (HTML 업로드/편집)
 * GET  /admin/docs/edit?docId=        자료 편집 (HTML 업로드/편집)
 * POST /admin/docs/save               자료 저장 (신규/수정)
 * POST /admin/docs/delete             자료 삭제 (소프트)
 * </pre>
 *
 * <p>HTML 파일(.html/.htm) 업로드는 편집 화면에서 브라우저가 파일을 읽어
 * HTML 편집 영역에 채우고(서버 업로드 없음), 원하는 대로 수정한 뒤
 * {@code /admin/docs/save} 로 저장합니다.</p>
 */
@WebServlet(name = "AdminDocsServlet", urlPatterns = {"/admin/docs", "/admin/docs/*"})
public class AdminDocsServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private static final String MENU = "docs";

    private final DocsService docsService = new DocsService();
    private final AdminLogDao logDao = new AdminLogDao();

    // ------------------------------------------------------------------
    //  GET
    // ------------------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/folder".equals(path)) {
            folderForm(req, resp);
            return;
        }
        if ("/new".equals(path) || "/edit".equals(path)) {
            docForm(req, resp, path);
            return;
        }

        // 목록
        List<Doc> docs = docsService.adminDocs();
        req.setAttribute("pageTitle", "자료 관리");
        req.setAttribute("tree", docsService.adminTree());
        req.setAttribute("flatFolders", docsService.flattenAdminTree());
        req.setAttribute("docsTreeJson", docsService.treeJson(true));
        req.setAttribute("docs", docs);
        req.setAttribute("docTotal", docs.size());
        req.setAttribute("publishedTotal", docsService.countPublished());
        adminRender(req, resp, "docs-list", MENU);
    }

    private void folderForm(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long id = longVal(req, "id", 0L);
        long parentId = longVal(req, "parentId", 0L);

        DocFolder folder;
        if (id > 0L) {
            folder = docsService.findFolder(id);
            if (folder == null) {
                flashError(req, "폴더를 찾을 수 없습니다.");
                redirect(req, resp, "/admin/docs");
                return;
            }
        } else {
            folder = new DocFolder();
            folder.setActive(true);
            folder.setParentId(parentId > 0L ? Long.valueOf(parentId) : null);
            folder.setSortOrder(0);
        }

        req.setAttribute("pageTitle", id > 0L ? "폴더 수정" : "폴더 추가");
        req.setAttribute("folder", folder);
        req.setAttribute("isEdit", id > 0L);
        req.setAttribute("flatFolders", docsService.flattenAdminTree());
        adminRender(req, resp, "docs-folder-form", MENU);
    }

    private void docForm(HttpServletRequest req, HttpServletResponse resp, String path)
            throws ServletException, IOException {
        long docId = longVal(req, "docId", 0L);
        long folderId = longVal(req, "folderId", 0L);

        Doc doc;
        if (docId > 0L) {
            doc = docsService.findAny(docId);
            if (doc == null) {
                flashError(req, "자료를 찾을 수 없습니다.");
                redirect(req, resp, "/admin/docs");
                return;
            }
        } else {
            doc = new Doc();
            doc.setStatus("PUBLISHED");
            doc.setFolderId(folderId > 0L ? Long.valueOf(folderId) : null);
        }

        req.setAttribute("pageTitle", docId > 0L ? "자료 편집" : "자료 추가");
        req.setAttribute("doc", doc);
        req.setAttribute("isEdit", docId > 0L);
        req.setAttribute("flatFolders", docsService.flattenAdminTree());
        adminRender(req, resp, "docs-form", MENU);
    }

    // ------------------------------------------------------------------
    //  POST
    // ------------------------------------------------------------------
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/folder/save".equals(path)) {
            saveFolder(req, resp);
        } else if ("/folder/delete".equals(path)) {
            deleteFolder(req, resp);
        } else if ("/save".equals(path)) {
            saveDoc(req, resp);
        } else if ("/delete".equals(path)) {
            deleteDoc(req, resp);
        } else {
            redirect(req, resp, "/admin/docs");
        }
    }

    private void saveFolder(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "folderId", 0L);

        DocFolder form = new DocFolder();
        form.setFolderId(id);
        form.setFolderName(str(req, "folderName"));
        form.setDescription(str(req, "description"));
        long parentId = longVal(req, "parentId", 0L);
        form.setParentId(parentId > 0L ? Long.valueOf(parentId) : null);
        form.setSortOrder(intVal(req, "sortOrder", 0));
        form.setActive(bool(req, "isActive"));

        if (form.getFolderName().isEmpty()) {
            flashError(req, "폴더 이름을 입력하세요.");
            redirect(req, resp, id > 0L ? "/admin/docs/folder?id=" + id
                    : "/admin/docs/folder" + (parentId > 0L ? "?parentId=" + parentId : ""));
            return;
        }

        long savedId;
        try {
            savedId = docsService.saveFolder(form);
        } catch (RuntimeException e) {
            flashError(req, "폴더 저장 중 오류가 발생했습니다: " + e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/docs/folder?id=" + id : "/admin/docs/folder");
            return;
        }

        logDao.write(adminId(req), id > 0L ? "UPDATE" : "CREATE", "DOC_FOLDER", savedId,
                (id > 0L ? "자료 폴더 수정: " : "자료 폴더 추가: ") + form.getFolderName(),
                WebUtil.clientIp(req));
        flash(req, "폴더가 저장되었습니다.");
        redirect(req, resp, "/admin/docs?folder=" + savedId);
    }

    private void deleteFolder(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "folderId", 0L);
        DocFolder f = docsService.findFolder(id);
        if (f == null) {
            flashError(req, "폴더를 찾을 수 없습니다.");
            redirect(req, resp, "/admin/docs");
            return;
        }
        String pathText = docsService.folderPathText(id);
        docsService.deleteFolder(id);
        logDao.write(adminId(req), "DELETE", "DOC_FOLDER", id,
                "자료 폴더 삭제(하위 포함): " + pathText, WebUtil.clientIp(req));
        flash(req, "폴더가 삭제되었습니다. (하위 폴더 포함)");
        redirect(req, resp, "/admin/docs");
    }

    private void saveDoc(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "docId", 0L);

        Doc form = new Doc();
        form.setDocId(id);
        form.setTitle(str(req, "title"));
        form.setSummary(str(req, "summary"));
        form.setHtmlBody(req.getParameter("htmlBody"));
        form.setStatus(str(req, "status"));
        form.setSourceName(str(req, "sourceName"));
        form.setSourceUrl(str(req, "sourceUrl"));
        form.setSortOrder(intVal(req, "sortOrder", 0));
        // 노출 옵션 (콘텐츠와 동일한 이름의 파라미터)
        form.setMain(bool(req, "isMain"));
        form.setFeatured(bool(req, "isFeatured"));
        form.setNotice(bool(req, "isNotice"));
        form.setAuthorId(adminId(req));
        long folderId = longVal(req, "folderId", 0L);
        form.setFolderId(folderId > 0L ? Long.valueOf(folderId) : null);

        if (form.getTitle().isEmpty()) {
            flashError(req, "자료 제목을 입력하세요.");
            redirect(req, resp, id > 0L ? "/admin/docs/edit?docId=" + id
                    : "/admin/docs/new" + (folderId > 0L ? "?folderId=" + folderId : ""));
            return;
        }

        long savedId;
        try {
            savedId = docsService.saveDoc(form);
        } catch (RuntimeException e) {
            flashError(req, "자료 저장 중 오류가 발생했습니다: " + e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/docs/edit?docId=" + id : "/admin/docs/new");
            return;
        }

        logDao.write(adminId(req), id > 0L ? "UPDATE" : "CREATE", "DOC", savedId,
                (id > 0L ? "자료 수정: " : "자료 추가: ") + form.getTitle(),
                WebUtil.clientIp(req));
        flash(req, "자료가 저장되었습니다.");
        redirect(req, resp, "/admin/docs/edit?docId=" + savedId);
    }

    private void deleteDoc(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "docId", 0L);
        Doc d = docsService.findAny(id);
        if (d == null) {
            flashError(req, "자료를 찾을 수 없습니다.");
            redirect(req, resp, "/admin/docs");
            return;
        }
        docsService.deleteDoc(id);
        logDao.write(adminId(req), "DELETE", "DOC", id,
                "자료 삭제: " + d.getTitle(), WebUtil.clientIp(req));
        flash(req, "자료가 삭제되었습니다.");
        redirect(req, resp, "/admin/docs");
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------
    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }
}
