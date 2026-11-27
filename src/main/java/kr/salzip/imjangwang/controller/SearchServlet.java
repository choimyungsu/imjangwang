package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 통합검색 /search?q=검색어&type=ALL
 * 검색 대상: 제목 / 본문 / 카테고리명 / 태그 / 출처명
 */
@WebServlet(name = "SearchServlet", urlPatterns = {"/search"})
public class SearchServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = WebUtil.str(req, "q", "").trim();
        if (keyword.length() > 100) {
            keyword = keyword.substring(0, 100);
        }
        String type = WebUtil.str(req, "type", "ALL");
        if (!isValidType(type)) {
            type = "ALL";
        }

        java.util.Map<String, Object> data = contentService.searchData(keyword, type, page(req), 10);

        req.setAttribute("pageTitle", keyword.isEmpty() ? "통합검색" : "'" + keyword + "' 검색결과");
        req.setAttribute("searchKeyword", keyword);
        req.setAttribute("data", data);
        req.setAttribute("noindex", keyword.isEmpty());
        render(req, resp, "search/index");
    }

    private boolean isValidType(String t) {
        return "ALL".equals(t) || "POST".equals(t) || "YOUTUBE".equals(t) || "IMAGE".equals(t)
                || "GALLERY".equals(t) || "LINK".equals(t) || "DOCUMENT".equals(t);
    }
}
