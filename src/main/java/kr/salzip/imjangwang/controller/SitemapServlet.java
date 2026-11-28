package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.dao.CategoryDao;
import kr.salzip.imjangwang.dao.ContentDao;
import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.model.Content;
import kr.salzip.imjangwang.util.AppConfig;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * SEO: /sitemap.xml (동적 생성)
 * 공개 콘텐츠·카테고리 URL 을 포함합니다. 관리자 영역은 제외.
 *
 * <p>WAR 파일명이 곧 컨텍스트 경로가 됩니다.
 * {@code ROOT.war} → "" , {@code salzip.war} → "/salzip".
 * sitemap 의 loc 는 실제 접근 가능한 URL 이어야 하므로 컨텍스트를 붙입니다.</p>
 */
@WebServlet(name = "SitemapServlet", urlPatterns = {"/sitemap.xml"})
public class SitemapServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ContentDao contentDao = new ContentDao();
    private final CategoryDao categoryDao = new CategoryDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/xml; charset=UTF-8");
        resp.setHeader("Cache-Control", "public, max-age=1800");
        // site.base.url 이 도메인 루트이므로 컨텍스트 경로를 붙여야 실제 URL 이 된다.
        String base = AppConfig.siteBaseUrl() + req.getContextPath();

        PrintWriter out = resp.getWriter();
        out.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        out.println("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");

        url(out, base + "/", "1.0", "daily");
        url(out, base + "/news", "0.9", "daily");

        List<Category> roots = categoryDao.findAll(true);
        for (Category c : roots) {
            if (c.isMonitoring()) {
                url(out, base + "/topic/" + WebUtil.url(c.getCategorySlug()), "0.8", "weekly");
            } else {
                url(out, base + "/category/" + WebUtil.url(c.getCategorySlug()), "0.7", "weekly");
            }
        }

        List<Content> contents = contentDao.findPublished(0, 2000);
        for (Content c : contents) {
            url(out, base + "/content/" + c.getContentId(), "0.6", "monthly", c.getPublishedAt());
        }

        out.println("</urlset>");
    }

    private void url(PrintWriter out, String loc, String priority, String freq) {
        url(out, loc, priority, freq, null);
    }

    private void url(PrintWriter out, String loc, String priority, String freq,
                     java.time.LocalDateTime lastmod) {
        out.print("  <url><loc>");
        out.print(escape(loc));
        out.print("</loc>");
        if (lastmod != null) {
            out.print("<lastmod>");
            out.print(lastmod.toLocalDate().toString());
            out.print("</lastmod>");
        }
        out.print("<changefreq>");
        out.print(freq);
        out.print("</changefreq><priority>");
        out.print(priority);
        out.println("</priority></url>");
    }

    private String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
