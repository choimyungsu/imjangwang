package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * 카테고리 / 주제 페이지.
 * /category/{slug}  : 카테고리 (하위 포함 최신)
 * /topic/{slug}     : 모니터링 주제 (동일 뷰, 히스토리 강조)
 */
@WebServlet(name = "CategoryServlet", urlPatterns = {"/category/*", "/topic/*"})
public class CategoryServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();
    private final CategoryService categoryService = new CategoryService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.sendRedirect(req.getContextPath() + "/news");
            return;
        }
        String slug = java.net.URLDecoder.decode(pathInfo.substring(1), "UTF-8");
        if (slug.endsWith("/")) {
            slug = slug.substring(0, slug.length() - 1);
        }
        String type = WebUtil.str(req, "type", "ALL");
        if (!isValidType(type)) {
            type = "ALL";
        }

        Map<String, Object> data = contentService.categoryData(slug, type, page(req), 10);
        if (data == null) {
            notFound(req, resp);
            return;
        }

        boolean topicMode = req.getServletPath().startsWith("/topic");
        kr.salzip.imjangwang.model.Category cat =
                (kr.salzip.imjangwang.model.Category) data.get("category");

        req.setAttribute("pageTitle", cat.getCategoryName());
        req.setAttribute("pageDescription", cat.getDescription());
        req.setAttribute("isTopic", topicMode);
        req.setAttribute("data", data);
        render(req, resp, "category/index");
    }

    private boolean isValidType(String t) {
        return "ALL".equals(t) || "POST".equals(t) || "YOUTUBE".equals(t) || "IMAGE".equals(t)
                || "GALLERY".equals(t) || "LINK".equals(t) || "DOCUMENT".equals(t);
    }
}
