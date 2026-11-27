package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * 카테고리 관리.
 * GET  /admin/categories            목록
 * GET  /admin/categories/new        신규 폼
 * GET  /admin/categories/edit?id=   수정 폼
 * POST /admin/categories/save       저장
 * POST /admin/categories/delete     삭제 (연결 콘텐츠 검사)
 * POST /admin/categories/sort       순서 변경
 */
@WebServlet(name = "CategoryManageServlet", urlPatterns = {"/admin/categories/*"})
public class CategoryManageServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final CategoryService categoryService = new CategoryService();
    private final AdminLogDao logDao = new AdminLogDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);
        if ("/new".equals(path) || "/edit".equals(path)) {
            long id = longVal(req, "id", 0L);
            Category cat = id > 0 ? categoryService.findById(id) : null;
            if (id > 0 && cat == null) {
                flashError(req, "카테고리를 찾을 수 없습니다.");
                redirect(req, resp, "/admin/categories");
                return;
            }
            if (cat == null) {
                cat = new Category();
                cat.setActive(true);
                cat.setSortOrder(0);
            }
            req.setAttribute("pageTitle", id > 0 ? "카테고리 수정" : "카테고리 등록");
            req.setAttribute("category", cat);
            req.setAttribute("options", categoryService.flatOptions());
            adminRender(req, resp, "category-form", "categories");
            return;
        }

        // 목록
        List<Category> tree = categoryService.tree(false);
        for (Category c : tree) {
            c.setContentCount(categoryService.findByParent(c.getCategoryId(), false).size());
        }
        req.setAttribute("pageTitle", "카테고리 관리");
        req.setAttribute("tree", tree);
        req.setAttribute("flat", categoryService.findAll(false));
        adminRender(req, resp, "categories", "categories");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);
        if ("/save".equals(path)) {
            save(req, resp);
        } else if ("/delete".equals(path)) {
            delete(req, resp);
        } else if ("/sort".equals(path)) {
            sort(req, resp);
        } else {
            redirect(req, resp, "/admin/categories");
        }
    }

    private void save(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "categoryId", 0L);
        Category form = new Category();
        form.setCategoryId(id);
        form.setCategoryName(str(req, "categoryName"));
        form.setCategorySlug(str(req, "categorySlug"));
        form.setDescription(str(req, "description"));
        form.setThumbnailPath(str(req, "thumbnailPath"));
        long parentId = longVal(req, "parentId", 0L);
        form.setParentId(parentId > 0 ? Long.valueOf(parentId) : null);
        form.setSortOrder(intVal(req, "sortOrder", 0));
        form.setActive(bool(req, "isActive"));
        form.setMonitoring(bool(req, "isMonitoring"));
        form.setMain(bool(req, "isMain"));

        if (form.getCategoryName().isEmpty()) {
            flashError(req, "카테고리명을 입력하세요.");
            redirect(req, resp, id > 0 ? "/admin/categories/edit?id=" + id : "/admin/categories/new");
            return;
        }
        long savedId = categoryService.save(form);
        logDao.write(adminId(req), id > 0 ? "UPDATE" : "CREATE", "CATEGORY", savedId,
                (id > 0 ? "카테고리 수정: " : "카테고리 등록: ") + form.getCategoryName(),
                WebUtil.clientIp(req));
        flash(req, "카테고리가 저장되었습니다.");
        redirect(req, resp, "/admin/categories");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "categoryId", 0L);
        Category cat = categoryService.findById(id);
        if (cat == null) {
            flashError(req, "카테고리를 찾을 수 없습니다.");
            redirect(req, resp, "/admin/categories");
            return;
        }
        String reason = categoryService.deleteBlockReason(id);
        if (reason != null) {
            flashError(req, reason);
            redirect(req, resp, "/admin/categories");
            return;
        }
        categoryService.softDelete(id);
        logDao.write(adminId(req), "DELETE", "CATEGORY", id,
                "카테고리 삭제: " + cat.getCategoryName(), WebUtil.clientIp(req));
        flash(req, "카테고리가 삭제되었습니다.");
        redirect(req, resp, "/admin/categories");
    }

    private void sort(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] ids = req.getParameterValues("sortIds");
        if (ids != null) {
            int order = 1;
            for (String s : ids) {
                try {
                    categoryService.updateSort(Long.parseLong(s.trim()), order++);
                } catch (NumberFormatException ignore) {
                    // skip
                }
            }
            logDao.write(adminId(req), "UPDATE", "CATEGORY", null, "카테고리 순서 변경",
                    WebUtil.clientIp(req));
            flash(req, "순서가 저장되었습니다.");
        }
        redirect(req, resp, "/admin/categories");
    }

    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }
}
