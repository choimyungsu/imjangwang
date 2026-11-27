package kr.salzip.imjangwang.controller;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * SEO: /robots.txt
 * 관리자 영역은 모든 검색엔진에서 제외합니다.
 */
@WebServlet(name = "RobotsServlet", urlPatterns = {"/robots.txt"})
public class RobotsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain; charset=UTF-8");
        resp.setHeader("Cache-Control", "public, max-age=86400");
        String base = req.getScheme() + "://" + req.getServerName()
                + (req.getServerPort() == 80 || req.getServerPort() == 443 ? "" : ":" + req.getServerPort())
                + req.getContextPath();
        PrintWriter out = resp.getWriter();
        out.println("User-agent: *");
        out.println("Allow: /");
        out.println("Disallow: /admin");
        out.println("Disallow: /admin/");
        out.println("Disallow: /media/");
        out.println();
        out.println("Sitemap: " + base + "/sitemap.xml");
    }
}
