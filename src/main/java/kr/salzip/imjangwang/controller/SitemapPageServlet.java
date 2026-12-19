package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.service.ContentService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * 사이트맵 — 화면 UI (/sitemap).
 *
 * <p>검색엔진용 XML({@code /sitemap.xml}, {@link SitemapServlet}) 은 그대로 두고,
 * 사람이 보는 사이트맵 지면을 별도로 제공합니다. 분야(카테고리) 트리를
 * 들여쓰기 목록으로 펼치고, 각 분야의 공개 콘텐츠 수 · 최근 콘텐츠 링크를
 * 함께 보여줍니다.</p>
 */
@WebServlet(name = "SitemapPageServlet", urlPatterns = {"/sitemap"})
public class SitemapPageServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 최근 콘텐츠 목록 크기. */
    private static final int LATEST_SIZE = 30;

    private final CategoryService categoryService = new CategoryService();
    private final ContentService contentService = new ContentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Map<String, Object> latest = contentService.newsData("ALL", 1, LATEST_SIZE);

        req.setAttribute("pageTitle", "사이트맵");
        req.setAttribute("pageDescription",
                "임장왕의 모든 지면을 한눈에 — 분야별 지면과 최근 콘텐츠 바로가기.");
        req.setAttribute("sitemapTree", categoryService.sitemapTree());
        req.setAttribute("latest", latest);
        render(req, resp, "sitemap/index");
    }
}
