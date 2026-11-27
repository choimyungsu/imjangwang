package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * 전체 소식 /news
 */
@WebServlet(name = "NewsServlet", urlPatterns = {"/news"})
public class NewsServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String type = WebUtil.str(req, "type", "ALL");
        if (!isValidType(type)) {
            type = "ALL";
        }
        int page = page(req);
        Map<String, Object> data = contentService.newsData(type, page, 12);

        req.setAttribute("pageTitle", "전체 소식");
        req.setAttribute("data", data);
        req.setAttribute("type", type);
        render(req, resp, "home/news");
    }

    private boolean isValidType(String t) {
        return "ALL".equals(t) || "POST".equals(t) || "YOUTUBE".equals(t) || "IMAGE".equals(t)
                || "GALLERY".equals(t) || "LINK".equals(t) || "DOCUMENT".equals(t);
    }
}
