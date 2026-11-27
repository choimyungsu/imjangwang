package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.Content;
import kr.salzip.imjangwang.model.ContentFile;
import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.service.FileStorageService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 콘텐츠 관리 (CMS).
 * GET  /admin/contents                목록
 * GET  /admin/contents/new            신규 폼
 * GET  /admin/contents/edit?id=       수정 폼
 * POST /admin/contents/save           저장 (DRAFT/PUBLISHED/PRIVATE)
 * POST /admin/contents/status         상태 변경
 * POST /admin/contents/delete         삭제
 * POST /admin/contents/file-delete    첨부 삭제
 */
@WebServlet(name = "ContentManageServlet", urlPatterns = {"/admin/contents/*"})
public class ContentManageServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();
    private final CategoryService categoryService = new CategoryService();
    private final FileStorageService storage = new FileStorageService();
    private final AdminLogDao logDao = new AdminLogDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);
        if ("/new".equals(path) || "/edit".equals(path)) {
            long id = longVal(req, "id", 0L);
            Content content = id > 0 ? contentService.findForEdit(id) : null;
            if (id > 0 && content == null) {
                flashError(req, "콘텐츠를 찾을 수 없습니다.");
                redirect(req, resp, "/admin/contents");
                return;
            }
            if (content == null) {
                content = new Content();
                content.setContentType(Content.TYPE_POST);
                content.setStatus(Content.STATUS_DRAFT);
            }
            req.setAttribute("pageTitle", id > 0 ? "콘텐츠 수정" : "콘텐츠 등록");
            req.setAttribute("content", content);
            req.setAttribute("options", categoryService.flatOptions());
            req.setAttribute("history", id > 0 ? contentService.history(id) : null);
            adminRender(req, resp, "content-form", "contents");
            return;
        }

        // 목록
        String status = str(req, "status");
        String type = str(req, "type");
        String keyword = str(req, "keyword");
        long catId = longVal(req, "categoryId", 0L);
        Map<String, Object> data = contentService.adminList(
                status.isEmpty() ? "ALL" : status,
                type.isEmpty() ? "ALL" : type,
                keyword,
                catId > 0 ? Long.valueOf(catId) : null,
                page(req), 15);

        req.setAttribute("pageTitle", "콘텐츠 관리");
        req.setAttribute("data", data);
        req.setAttribute("options", categoryService.flatOptions());
        adminRender(req, resp, "contents", "contents");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);
        if ("/save".equals(path)) {
            save(req, resp);
        } else if ("/status".equals(path)) {
            status(req, resp);
        } else if ("/delete".equals(path)) {
            delete(req, resp);
        } else if ("/file-delete".equals(path)) {
            fileDelete(req, resp);
        } else {
            redirect(req, resp, "/admin/contents");
        }
    }

    private void save(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long id = longVal(req, "contentId", 0L);

        Content c = new Content();
        c.setContentId(id);
        c.setTitle(str(req, "title"));
        c.setSummary(str(req, "summary"));
        c.setBody(req.getParameter("body"));
        c.setContentType(validType(str(req, "contentType")));
        c.setThumbnailPath(str(req, "thumbnailPath"));
        c.setSourceName(str(req, "sourceName"));
        c.setSourceUrl(str(req, "sourceUrl"));
        c.setStatus(validStatus(str(req, "status")));
        c.setFeatured(bool(req, "isFeatured"));
        c.setNotice(bool(req, "isNotice"));
        c.setMain(bool(req, "isMain"));
        c.setAuthorId(adminId(req));

        String publishedAt = str(req, "publishedAt");
        if (!publishedAt.isEmpty()) {
            try {
                c.setPublishedAt(LocalDateTime.parse(publishedAt.replace(' ', 'T')));
            } catch (Exception ignore) {
                c.setPublishedAt(null);
            }
        }

        if (c.getTitle().isEmpty()) {
            req.setAttribute("pageTitle", id > 0 ? "콘텐츠 수정" : "콘텐츠 등록");
            req.setAttribute("content", c);
            req.setAttribute("options", categoryService.flatOptions());
            req.setAttribute("formError", "제목을 입력하세요.");
            adminRender(req, resp, "content-form", "contents");
            return;
        }

        long[] categoryIds = WebUtil.longParams(req, "categoryIds");
        long[] fileIds = WebUtil.longParams(req, "fileIds");

        long savedId = contentService.save(c, categoryIds, str(req, "tags"), fileIds,
                str(req, "youtubeUrl"), str(req, "externalUrl"), str(req, "linkTitle"), adminId(req));

        logDao.write(adminId(req), id > 0 ? "UPDATE" : "CREATE", "CONTENT", savedId,
                (id > 0 ? "콘텐츠 수정: " : "콘텐츠 등록: ") + c.getTitle(), WebUtil.clientIp(req));

        flash(req, "콘텐츠가 저장되었습니다. (상태: " + c.getStatusLabel() + ")");
        redirect(req, resp, "/admin/contents/edit?id=" + savedId);
    }

    private void status(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "contentId", 0L);
        String status = validStatus(str(req, "status"));
        contentService.changeStatus(id, status, adminId(req));
        logDao.write(adminId(req), "UPDATE", "CONTENT", id, "상태 변경: " + status, WebUtil.clientIp(req));
        flash(req, "상태가 변경되었습니다.");
        redirect(req, resp, backToList(req));
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "contentId", 0L);
        contentService.delete(id, adminId(req));
        logDao.write(adminId(req), "DELETE", "CONTENT", id, "콘텐츠 삭제", WebUtil.clientIp(req));
        flash(req, "콘텐츠가 삭제되었습니다.");
        redirect(req, resp, "/admin/contents");
    }

    private void fileDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long fileId = longVal(req, "fileId", 0L);
        long contentId = longVal(req, "contentId", 0L);
        ContentFile f = contentService.findFile(fileId);
        if (f != null) {
            contentService.removeFile(fileId);
            storage.deletePhysical(f.getFilePath());
            flash(req, "첨부파일이 삭제되었습니다.");
        }
        redirect(req, resp, "/admin/contents/edit?id=" + contentId);
    }

    private String backToList(HttpServletRequest req) {
        String s = str(req, "back");
        return s.startsWith("/admin/contents") ? s : "/admin/contents";
    }

    private String validType(String t) {
        if (Content.TYPE_YOUTUBE.equals(t) || Content.TYPE_IMAGE.equals(t) || Content.TYPE_GALLERY.equals(t)
                || Content.TYPE_LINK.equals(t) || Content.TYPE_DOCUMENT.equals(t)) {
            return t;
        }
        return Content.TYPE_POST;
    }

    private String validStatus(String s) {
        if (Content.STATUS_PUBLISHED.equals(s) || Content.STATUS_PRIVATE.equals(s)) {
            return s;
        }
        return Content.STATUS_DRAFT;
    }

    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }
}
