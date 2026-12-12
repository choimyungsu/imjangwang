package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.RoadService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 도로(공사 노선) 공개 API.
 *
 * <ul>
 *   <li>{@code GET /api/road/roads} — 공개 도로 전체 (선형·지점·사진 포함)</li>
 * </ul>
 *
 * <p>도로보기(/road) 화면이 이 API 를 읽어 지도에 그립니다.
 * 관리자가 DB 에 등록·수정하면 화면은 새로고침만으로 반영됩니다.</p>
 */
@WebServlet(name = "RoadApiServlet", urlPatterns = {"/api/road/roads"})
public class RoadApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final RoadService roadService = new RoadService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String json;
        try {
            json = roadService.publicJson();
        } catch (RuntimeException e) {
            // DB 미설정·오류 시에도 화면이 깨지지 않도록 빈 목록을 돌려줍니다.
            json = "{\"roads\":[],\"total\":0,\"error\":true}";
        }

        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentLength(bytes.length);
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("X-Robots-Tag", "noindex, nofollow");

        OutputStream os = resp.getOutputStream();
        os.write(bytes);
        os.flush();
    }
}
