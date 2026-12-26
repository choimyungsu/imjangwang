package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.service.DocsService;
import kr.salzip.imjangwang.util.AppConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 메인 화면 (지역신문형).
 * 헤드라인 + 주요 뉴스 + 분야별 + 지역/모니터링 주제 + 영상 + 인기.
 */
@WebServlet(name = "HomeServlet", urlPatterns = {"/home"})
public class HomeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();
    private final DocsService docsService = new DocsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int headlineCount = 1;
        int newsCount = 6;
        try {
            headlineCount = AppConfig.intProp("main.headline.count", 1);
            newsCount = AppConfig.intProp("main.news.count", 6);
        } catch (RuntimeException ignore) {
            // 기본값 유지
        }

        req.setAttribute("pageTitle", null); // 메인은 기본 타이틀
        req.setAttribute("data", contentService.homeData(headlineCount, newsCount));
        // 자료(iw_doc) 노출 옵션 — 헤드라인 / 공지 / 메인 노출로 지정된 공개 자료만
        req.setAttribute("homeDocs", docsService.homeDocs(6));
        render(req, resp, "home/index");
    }
}
