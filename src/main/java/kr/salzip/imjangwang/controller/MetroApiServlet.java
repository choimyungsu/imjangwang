package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.MetroService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 전철노선 공개 API.
 *
 * <ul>
 *   <li>{@code GET /api/metro/lines} — 공개 노선 전체</li>
 *   <li>{@code GET /api/metro/lines?ids=1,3} — 선택한 노선만</li>
 * </ul>
 *
 * <p>전철노선보기(/network) 화면이 이 API 를 읽어 노선을 그립니다.
 * 관리자가 DB 에 등록·수정하면 화면은 새로고침만으로 반영됩니다.</p>
 */
@WebServlet(name = "MetroApiServlet", urlPatterns = {"/api/metro/lines"})
public class MetroApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final MetroService metroService = new MetroService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long[] ids = parseIds(req.getParameter("ids"));

        String json;
        try {
            json = metroService.publicLinesJson(ids);
        } catch (RuntimeException e) {
            // DB 미설정·오류 시에도 화면이 깨지지 않도록 빈 목록을 돌려줍니다.
            json = "{\"lines\":[],\"total\":0,\"error\":true}";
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

    /** "1,3,5" → [1,3,5] */
    private long[] parseIds(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new long[0];
        }
        List<Long> out = new ArrayList<Long>();
        for (String part : raw.split(",")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                long v = Long.parseLong(t);
                if (v > 0L) {
                    out.add(v);
                }
            } catch (NumberFormatException ignore) {
                // 잘못된 값은 건너뜁니다.
            }
        }
        long[] arr = new long[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }
}
