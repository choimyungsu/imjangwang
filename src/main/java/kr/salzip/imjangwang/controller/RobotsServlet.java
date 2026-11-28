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
 *
 * <p>Cafe24 에 WAR 를 어떤 이름으로 올리느냐에 따라 컨텍스트 경로가 달라집니다.
 * {@code ROOT.war} → "" (도메인 루트), {@code salzip.war} → "/salzip".
 * Disallow 경로에도 컨텍스트를 붙여야 실제 관리자 URL 과 일치합니다.</p>
 */
@WebServlet(name = "RobotsServlet", urlPatterns = {"/robots.txt"})
public class RobotsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain; charset=UTF-8");
        resp.setHeader("Cache-Control", "public, max-age=86400");

        String ctx = req.getContextPath();   // ROOT 배포 시 "" , salzip.war 배포 시 "/salzip"
        String origin = req.getScheme() + "://" + req.getServerName()
                + (req.getServerPort() == 80 || req.getServerPort() == 443 ? "" : ":" + req.getServerPort());

        PrintWriter out = resp.getWriter();
        out.println("User-agent: *");
        out.println("Allow: " + ctx + "/");
        out.println("Disallow: " + ctx + "/admin");
        out.println("Disallow: " + ctx + "/admin/");
        out.println("Disallow: " + ctx + "/media/");
        out.println();
        out.println("Sitemap: " + origin + ctx + "/sitemap.xml");
    }
}
