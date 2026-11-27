package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.Content;
import kr.salzip.imjangwang.service.ContentService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 콘텐츠 상세 /content/{id}
 * 유형별로 다른 뷰를 렌더링합니다 (POST / YOUTUBE / IMAGE / GALLERY / LINK / DOCUMENT).
 */
@WebServlet(name = "ContentServlet", urlPatterns = {"/content/*"})
public class ContentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        long id = 0L;
        if (pathInfo != null && pathInfo.length() > 1) {
            try {
                id = Long.parseLong(pathInfo.substring(1).replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignore) {
                id = 0L;
            }
        }
        if (id <= 0) {
            notFound(req, resp);
            return;
        }

        Content content = contentService.detail(id, true);
        if (content == null) {
            notFound(req, resp);
            return;
        }

        // 조회수 (동일 방문자 중복 방지: IP+UA 해시 → DB UNIQUE)
        String viewerKey = viewerKey(req);
        contentService.countView(id, viewerKey);
        content.setViewCount(content.getViewCount() + 1);

        req.setAttribute("pageTitle", content.getTitle());
        req.setAttribute("pageDescription", content.getSummaryOrBody());
        req.setAttribute("ogImage", content.getThumbUrl());
        req.setAttribute("content", content);
        req.setAttribute("related", contentService.related(id, 4));
        req.setAttribute("prev", contentService.prevOf(content));
        req.setAttribute("next", contentService.nextOf(content));
        req.setAttribute("history", contentService.history(id));

        render(req, resp, "content/index");
    }

    private String viewerKey(HttpServletRequest req) {
        String raw = WebUtil.clientIp(req) + "|" + String.valueOf(req.getHeader("User-Agent"));
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                sb.append(String.format("%02x", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(Math.abs(raw.hashCode()));
        }
    }
}
