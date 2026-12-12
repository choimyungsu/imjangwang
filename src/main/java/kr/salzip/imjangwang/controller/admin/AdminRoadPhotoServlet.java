package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.RoadPhoto;
import kr.salzip.imjangwang.model.RoadSite;
import kr.salzip.imjangwang.service.RoadPhotoStorage;
import kr.salzip.imjangwang.service.RoadService;
import kr.salzip.imjangwang.util.MultipartUtil;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 도로 사진 업로드 (관리자 전용, AJAX).
 *
 * <p>{@code POST /admin/road/photo/upload} — {@code multipart/form-data}</p>
 *
 * <p>파라미터</p>
 * <ul>
 *   <li>{@code siteId} — 사진을 붙일 지점 (필수)</li>
 *   <li>{@code period} — 기간대 (예: 2026-01, 1단계). 없으면 "미분류"</li>
 *   <li>{@code takenAt} — 촬영일 (선택, yyyy-MM-dd)</li>
 *   <li>{@code caption} — 설명 (선택)</li>
 *   <li>{@code files} — 사진 파일 여러 개</li>
 * </ul>
 *
 * <p>한 번에 여러 장을 올릴 수 있고, 모두 <b>같은 기간대</b>로 묶입니다.
 * 응답은 등록된 사진 목록 JSON 입니다.</p>
 */
@WebServlet(name = "AdminRoadPhotoServlet", urlPatterns = {"/admin/road/photo/upload"})
@MultipartConfig(fileSizeThreshold = 1024 * 512, maxFileSize = 20L * 1024 * 1024,
        maxRequestSize = 120L * 1024 * 1024)
public class AdminRoadPhotoServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final RoadService roadService = new RoadService();
    private final RoadPhotoStorage storage = new RoadPhotoStorage();
    private final AdminLogDao logDao = new AdminLogDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (adminId(req) <= 0L) {
            writeJson(resp, 401, "{\"ok\":false,\"error\":\"관리자 로그인이 필요합니다.\"}");
            return;
        }

        long siteId;
        try {
            siteId = Long.parseLong(trim(req.getParameter("siteId")));
        } catch (NumberFormatException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"사진을 붙일 지점을 지정하세요.\"}");
            return;
        }

        RoadSite site = roadService.findSite(siteId);
        if (site == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"지점을 찾을 수 없습니다.\"}");
            return;
        }

        String period = trim(req.getParameter("period"));
        String caption = trim(req.getParameter("caption"));
        LocalDate takenAt = parseDate(trim(req.getParameter("takenAt")));

        List<RoadPhoto> saved = new ArrayList<RoadPhoto>();
        try {
            Collection<Part> parts = req.getParts();
            for (Part part : parts) {
                if (MultipartUtil.getSubmittedFileName(part) == null) {
                    continue;
                }
                RoadPhotoStorage.Stored s = storage.storePhoto(part);
                if (s == null) {
                    continue;
                }
                RoadPhoto p = roadService.addPhoto(siteId, period, takenAt, caption,
                        s.relativePath, s.originalName, s.mimeType, s.size);
                saved.add(p);
            }
        } catch (IOException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":" + quote(e.getMessage() == null
                    ? "업로드에 실패했습니다." : e.getMessage()) + "}");
            return;
        } catch (IllegalStateException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"파일 용량이 허용치를 초과했습니다.\"}");
            return;
        } catch (IllegalArgumentException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":" + quote(e.getMessage()) + "}");
            return;
        }

        if (saved.isEmpty()) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"선택된 사진이 없습니다.\"}");
            return;
        }

        logDao.write(adminId(req), "CREATE", "ROAD_PHOTO", Long.valueOf(siteId),
                "도로 사진 " + saved.size() + "장 업로드: " + site.getSiteNameOrCode()
                        + " (" + site.getSiteCode() + ", 기간대 " + (period.isEmpty() ? "미분류" : period) + ")",
                WebUtil.clientIp(req));

        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"ok\":true,\"siteId\":").append(siteId)
          .append(",\"count\":").append(saved.size())
          .append(",\"photos\":[");
        for (int i = 0; i < saved.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            RoadPhoto p = saved.get(i);
            sb.append('{')
              .append("\"photoId\":").append(p.getPhotoId()).append(',')
              .append("\"period\":").append(quote(p.getPeriodLabel())).append(',')
              .append("\"takenAt\":").append(quote(p.getTakenAtText())).append(',')
              .append("\"caption\":").append(quote(p.getCaption())).append(',')
              .append("\"url\":").append(quote(req.getContextPath() + p.getUrl())).append(',')
              .append("\"originalName\":").append(quote(p.getOriginalName())).append(',')
              .append("\"sizeText\":").append(quote(p.getSizeText()))
              .append('}');
        }
        sb.append("]}");
        writeJson(resp, 200, sb.toString());
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String s = raw.replace('.', '-').replace('/', '-');
        try {
            return s.length() == 7 ? LocalDate.parse(s + "-01") : LocalDate.parse(s);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String quote(String s) {
        return "\"" + RoadService.esc(s) + "\"";
    }

    private static void writeJson(HttpServletResponse resp, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        resp.setStatus(status);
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
