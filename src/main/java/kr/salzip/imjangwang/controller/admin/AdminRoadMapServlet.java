package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.Road;
import kr.salzip.imjangwang.model.RoadPhoto;
import kr.salzip.imjangwang.model.RoadSite;
import kr.salzip.imjangwang.service.RoadPhotoStorage;
import kr.salzip.imjangwang.service.RoadService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 도로 <b>지도 편집</b> 관리자 API.
 *
 * <p>도로보기(/road) 화면에서 관리자로 로그인한 경우에만 쓰입니다.
 * {@code /admin/*} 아래에 있으므로 {@code AdminAuthFilter}(관리자 세션)와
 * {@code CsrfFilter}(X-CSRF-Token) 가 자동으로 적용됩니다.</p>
 *
 * <pre>
 * GET  /admin/road/map/roads            관리자용 도로 JSON (도로·지점·사진 ID 포함)
 * GET  /admin/road/map/site/photos      한 지점의 사진 JSON  ?siteId=
 * POST /admin/road/map/road/create      지도에서 도로 신규  {name, color, colorDark, points}
 * POST /admin/road/map/road/meta        도로 정보 수정       {roadId, name, shortName, workPeriod, ...}
 * POST /admin/road/map/road/points      선형 좌표 통째 교체  {roadId, points:"lat,lng;..."}
 * POST /admin/road/map/road/delete      도로 삭제(소프트)    {roadId}
 * POST /admin/road/map/site/create      사진 지점 추가       {roadId, name, lat, lng, address, connectRoad}
 * POST /admin/road/map/site/update      지점 정보 수정       {siteId, name, lat, lng, address, connectRoad}
 * POST /admin/road/map/site/move        지점 위치만 이동     {siteId, lat, lng}
 * POST /admin/road/map/site/delete      지점 삭제            {siteId}
 * POST /admin/road/map/photo/update     사진 설명·기간대     {photoId, period, takenAt, caption}
 * POST /admin/road/map/photo/delete     사진 삭제            {photoId}
 * </pre>
 *
 * <p>사진 파일 업로드는 멀티파트라 별도 서블릿
 * ({@code POST /admin/road/photo/upload}) 이 처리합니다.</p>
 */
@WebServlet(name = "AdminRoadMapServlet", urlPatterns = {"/admin/road/map/*"})
public class AdminRoadMapServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final RoadService roadService = new RoadService();
    private final RoadPhotoStorage photoStorage = new RoadPhotoStorage();
    private final AdminLogDao logDao = new AdminLogDao();

    // ------------------------------------------------------------------
    //  GET
    // ------------------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/roads".equals(path) || "/".equals(path) || "".equals(path)) {
            String json;
            try {
                json = roadService.adminJson();
            } catch (RuntimeException e) {
                writeJson(resp, 500, "{\"ok\":false,\"error\":" + quote("도로를 불러오지 못했습니다: "
                        + e.getMessage()) + "}");
                return;
            }
            writeJson(resp, 200, "{\"ok\":true," + stripLeadingBrace(json));
            return;
        }

        if ("/site/photos".equals(path)) {
            long siteId = parseLong(req.getParameter("siteId"));
            RoadSite site = roadService.findSite(siteId);
            if (site == null) {
                writeJson(resp, 404, "{\"ok\":false,\"error\":\"지점을 찾을 수 없습니다.\"}");
                return;
            }
            List<RoadPhoto> photos = roadService.sitePhotos(siteId);
            StringBuilder sb = new StringBuilder(256);
            sb.append("{\"ok\":true,\"siteId\":").append(siteId);
            sb.append(",\"siteName\":").append(quote(site.getSiteNameOrCode()));
            sb.append(",\"photos\":[");
            for (int i = 0; i < photos.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                RoadPhoto p = photos.get(i);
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
            return;
        }

        writeJson(resp, 404, "{\"ok\":false,\"error\":\"알 수 없는 요청입니다.\"}");
    }

    // ------------------------------------------------------------------
    //  POST
    // ------------------------------------------------------------------
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        /* 이중 방어: AdminAuthFilter 가 이미 막지만, 세션이 없으면 어떤 쓰기도 허용하지 않습니다. */
        if (adminId(req) <= 0L) {
            writeJson(resp, 401, "{\"ok\":false,\"error\":\"관리자 로그인이 필요합니다.\"}");
            return;
        }

        String path = path(req);
        Map<String, String> body = readBody(req);

        try {
            if ("/road/create".equals(path)) {
                createRoad(req, resp, body);
                return;
            }
            if ("/road/meta".equals(path)) {
                updateMeta(req, resp, body);
                return;
            }
            if ("/road/points".equals(path)) {
                savePoints(req, resp, body);
                return;
            }
            if ("/road/delete".equals(path)) {
                deleteRoad(req, resp, body);
                return;
            }
            if ("/site/create".equals(path)) {
                createSite(req, resp, body);
                return;
            }
            if ("/site/update".equals(path)) {
                updateSite(req, resp, body);
                return;
            }
            if ("/site/move".equals(path)) {
                moveSite(req, resp, body);
                return;
            }
            if ("/site/delete".equals(path)) {
                deleteSite(req, resp, body);
                return;
            }
            if ("/photo/update".equals(path)) {
                updatePhoto(req, resp, body);
                return;
            }
            if ("/photo/delete".equals(path)) {
                deletePhoto(req, resp, body);
                return;
            }

            writeJson(resp, 404, "{\"ok\":false,\"error\":\"알 수 없는 요청입니다.\"}");
        } catch (IllegalArgumentException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":" + quote(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":" + quote("처리 중 오류: " + e.getMessage()) + "}");
        }
    }

    // ------------------------------------------------------------------
    //  도로
    // ------------------------------------------------------------------

    /** 지도에서 새 도로를 그려 저장합니다. */
    private void createRoad(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        String name = strOf(body, "name").trim();
        if (name.isEmpty()) {
            name = "새 도로";
        }

        Road road = new Road();
        road.setRoadName(name);
        road.setShortName(name.length() > 20 ? name.substring(0, 20) : name);
        road.setColor(emptyToDefault(strOf(body, "color"), "#1D4ED8"));
        road.setColorDark(strOf(body, "colorDark"));
        road.setWorkPeriod(strOf(body, "workPeriod"));
        road.setConnectRoad(strOf(body, "connectRoad"));
        road.setContractor(strOf(body, "contractor"));
        road.setDescription(strOf(body, "description"));
        road.setSortOrder(roadService.nextSortOrder());
        road.setActive(true);

        // 코드 자동 생성 — 중복이면 -2, -3 … 을 붙입니다.
        String base = RoadService.slugify(name);
        String code = base;
        int n = 2;
        while (roadService.isCodeTaken(code, 0L) && n < 900) {
            code = base + "-" + n;
            n++;
        }
        road.setRoadCode(code);

        long roadId = roadService.save(road);

        // 선형 좌표
        List<double[]> pts = parsePoints(strOf(body, "points"));
        int saved = roadService.savePoints(roadId, pts);

        logDao.write(adminId(req), "CREATE", "ROAD", Long.valueOf(roadId),
                "지도에서 도로 생성: " + name + " (선형 " + saved + "점)", WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"roadId\":" + roadId
                + ",\"code\":" + quote(road.getRoadCode())
                + ",\"name\":" + quote(road.getRoadName())
                + ",\"points\":" + saved + "}");
    }

    /** 도로 정보(도로명·공사기간·접속도로 등)를 수정합니다. */
    private void updateMeta(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long roadId = longOf(body, "roadId");
        Road road = roadService.findById(roadId);
        if (road == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"도로를 찾을 수 없습니다.\"}");
            return;
        }

        String name = strOf(body, "name").trim();
        if (!name.isEmpty()) {
            road.setRoadName(name);
        }
        String shortName = strOf(body, "shortName").trim();
        if (!shortName.isEmpty()) {
            road.setShortName(shortName);
        }
        if (has(body, "color")) {
            road.setColor(emptyToDefault(strOf(body, "color"), "#1D4ED8"));
        }
        if (has(body, "workPeriod")) {
            road.setWorkPeriod(strOf(body, "workPeriod"));
        }
        if (has(body, "connectRoad")) {
            road.setConnectRoad(strOf(body, "connectRoad"));
        }
        if (has(body, "contractor")) {
            road.setContractor(strOf(body, "contractor"));
        }
        if (has(body, "description")) {
            road.setDescription(strOf(body, "description"));
        }
        if (has(body, "workStart")) {
            road.setWorkStart(parseDate(strOf(body, "workStart")));
        }
        if (has(body, "workEnd")) {
            road.setWorkEnd(parseDate(strOf(body, "workEnd")));
        }

        roadService.save(road);

        logDao.write(adminId(req), "UPDATE", "ROAD", Long.valueOf(roadId),
                "도로 정보 수정: " + road.getRoadName(), WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"roadId\":" + roadId
                + ",\"name\":" + quote(road.getRoadName())
                + ",\"workPeriod\":" + quote(road.getWorkPeriodText()) + "}");
    }

    /** 선형 좌표를 통째로 교체합니다 (도로 다시 그리기). */
    private void savePoints(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long roadId = longOf(body, "roadId");
        List<double[]> pts = parsePoints(strOf(body, "points"));
        int saved = roadService.savePoints(roadId, pts);

        logDao.write(adminId(req), "UPDATE", "ROAD", Long.valueOf(roadId),
                "도로 선형 수정: 선형 " + saved + "점", WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"roadId\":" + roadId + ",\"points\":" + saved + "}");
    }

    private void deleteRoad(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long roadId = longOf(body, "roadId");
        Road road = roadService.findById(roadId);
        if (road == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"도로를 찾을 수 없습니다.\"}");
            return;
        }
        roadService.delete(roadId);
        logDao.write(adminId(req), "DELETE", "ROAD", Long.valueOf(roadId),
                "도로 삭제: " + road.getRoadName(), WebUtil.clientIp(req));
        writeJson(resp, 200, "{\"ok\":true,\"roadId\":" + roadId + "}");
    }

    // ------------------------------------------------------------------
    //  사진 지점
    // ------------------------------------------------------------------

    private void createSite(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long roadId = longOf(body, "roadId");
        String name = strOf(body, "name").trim();
        double lat = doubleOf(body, "lat");
        double lng = doubleOf(body, "lng");

        /* roadId 0 = 도로에 속하지 않는 독립 지점 */
        RoadSite site = roadService.addSite(roadId, name, lat, lng,
                strOf(body, "address"), strOf(body, "connectRoad"));

        boolean standalone = site.getRoadId() <= 0L;
        logDao.write(adminId(req), "CREATE", "ROAD_SITE", Long.valueOf(site.getSiteId()),
                (standalone ? "도로 독립 사진 지점 추가: " : "도로 사진 지점 추가: ")
                        + site.getSiteNameOrCode() + " (" + site.getSiteCode() + ")",
                WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"siteId\":" + site.getSiteId()
                + ",\"code\":" + quote(site.getSiteCode())
                + ",\"name\":" + quote(site.getSiteName())
                + ",\"standalone\":" + standalone + "}");
    }

    private void updateSite(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long siteId = longOf(body, "siteId");
        RoadSite old = roadService.findSite(siteId);
        if (old == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"지점을 찾을 수 없습니다.\"}");
            return;
        }
        // 위도/경도가 넘어오지 않으면 기존 값을 유지합니다.
        String latRaw = strOf(body, "lat").trim();
        String lngRaw = strOf(body, "lng").trim();
        double lat = latRaw.isEmpty() ? old.getLat() : doubleOf(body, "lat");
        double lng = lngRaw.isEmpty() ? old.getLng() : doubleOf(body, "lng");

        String name = strOf(body, "name").trim();
        if (name.isEmpty()) {
            name = old.getSiteName();
        }
        String address = has(body, "address") ? strOf(body, "address") : old.getAddress();
        String connectRoad = has(body, "connectRoad") ? strOf(body, "connectRoad") : old.getConnectRoad();

        roadService.updateSite(siteId, name, lat, lng, address, connectRoad);

        logDao.write(adminId(req), "UPDATE", "ROAD_SITE", Long.valueOf(siteId),
                "도로 사진 지점 수정: " + name, WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"siteId\":" + siteId + ",\"name\":" + quote(name) + "}");
    }

    /** 지점을 지도에서 끌어 옮길 때 — 이름·설명은 그대로 두고 좌표만 바꿉니다. */
    private void moveSite(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long siteId = longOf(body, "siteId");
        RoadSite old = roadService.findSite(siteId);
        if (old == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"지점을 찾을 수 없습니다.\"}");
            return;
        }
        double lat = doubleOf(body, "lat");
        double lng = doubleOf(body, "lng");

        roadService.updateSite(siteId, old.getSiteName(), lat, lng,
                old.getAddress(), old.getConnectRoad());

        writeJson(resp, 200, "{\"ok\":true,\"siteId\":" + siteId
                + ",\"lat\":" + fmt(lat) + ",\"lng\":" + fmt(lng) + "}");
    }

    private void deleteSite(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long siteId = longOf(body, "siteId");
        RoadSite site = roadService.findSite(siteId);
        if (site == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"지점을 찾을 수 없습니다.\"}");
            return;
        }
        // 사진 파일도 함께 지웁니다.
        for (RoadPhoto p : roadService.sitePhotos(siteId)) {
            photoStorage.delete(p.getFilePath());
        }
        roadService.deleteSite(siteId);

        logDao.write(adminId(req), "DELETE", "ROAD_SITE", Long.valueOf(siteId),
                "도로 사진 지점 삭제: " + site.getSiteNameOrCode() + " (" + site.getSiteCode() + ")",
                WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"siteId\":" + siteId + "}");
    }

    // ------------------------------------------------------------------
    //  사진 (설명·기간대 수정 / 삭제)
    // ------------------------------------------------------------------

    private void updatePhoto(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long photoId = longOf(body, "photoId");
        RoadPhoto p = roadService.findPhoto(photoId);
        if (p == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"사진을 찾을 수 없습니다.\"}");
            return;
        }
        String period = has(body, "period") ? strOf(body, "period") : p.getPeriodLabel();
        String caption = has(body, "caption") ? strOf(body, "caption") : p.getCaption();
        LocalDate takenAt = has(body, "takenAt") ? parseDate(strOf(body, "takenAt")) : p.getTakenAt();

        roadService.updatePhoto(photoId, period, takenAt, caption);

        logDao.write(adminId(req), "UPDATE", "ROAD_PHOTO", Long.valueOf(photoId),
                "도로 사진 정보 수정: 기간대 " + period, WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"photoId\":" + photoId + "}");
    }

    private void deletePhoto(HttpServletRequest req, HttpServletResponse resp, Map<String, String> body)
            throws IOException {
        long photoId = longOf(body, "photoId");
        RoadPhoto p = roadService.findPhoto(photoId);
        if (p == null) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"사진을 찾을 수 없습니다.\"}");
            return;
        }
        String path = roadService.deletePhoto(photoId);
        if (path != null) {
            photoStorage.delete(path);
        }
        logDao.write(adminId(req), "DELETE", "ROAD_PHOTO", Long.valueOf(photoId),
                "도로 사진 삭제: " + p.getOriginalName(), WebUtil.clientIp(req));
        writeJson(resp, 200, "{\"ok\":true,\"photoId\":" + photoId + "}");
    }

    // ------------------------------------------------------------------
    //  요청 본문 파싱 (JSON 한 겹 또는 form 파라미터)
    // ------------------------------------------------------------------

    private static Map<String, String> readBody(HttpServletRequest req) throws IOException {
        Map<String, String> out = new LinkedHashMap<String, String>();

        String ct = req.getContentType();
        boolean json = ct != null && ct.toLowerCase().contains("application/json");

        if (!json) {
            // form-urlencoded
            for (Object key : req.getParameterMap().keySet()) {
                String k = String.valueOf(key);
                String v = req.getParameter(k);
                out.put(k, v == null ? "" : v);
            }
            if (!out.isEmpty()) {
                return out;
            }
        }

        StringBuilder sb = new StringBuilder(256);
        BufferedReader r = req.getReader();
        String line;
        while ((line = r.readLine()) != null) {
            sb.append(line);
        }
        parseFlatJson(sb.toString(), out);
        return out;
    }

    /** 한 겹짜리 JSON 객체를 Map 으로 (중첩 배열은 "a,b,c" 문자열로 눌러 담음). */
    private static void parseFlatJson(String json, Map<String, String> out) {
        if (json == null) {
            return;
        }
        int i = json.indexOf('{');
        if (i < 0) {
            return;
        }
        i++;
        int n = json.length();

        while (i < n) {
            char c = json.charAt(i);
            if (c == '}') {
                break;
            }
            if (c == '"') {
                int[] kp = new int[1];
                kp[0] = i;
                String key = readJsonString(json, kp);
                i = kp[0];

                while (i < n && json.charAt(i) != ':') {
                    i++;
                }
                if (i >= n) {
                    break;
                }
                i++; // ':'
                while (i < n && Character.isWhitespace(json.charAt(i))) {
                    i++;
                }
                if (i >= n) {
                    break;
                }

                char v = json.charAt(i);
                if (v == '"') {
                    int[] vp = new int[1];
                    vp[0] = i;
                    out.put(key, readJsonString(json, vp));
                    i = vp[0];
                } else if (v == '[') {
                    StringBuilder arr = new StringBuilder();
                    int depth = 0;
                    while (i < n) {
                        char ch = json.charAt(i);
                        if (ch == '[') {
                            depth++;
                            i++;
                            continue;
                        }
                        if (ch == ']') {
                            depth--;
                            i++;
                            if (depth <= 0) {
                                break;
                            }
                            continue;
                        }
                        if (ch == '"') {
                            int[] vp = new int[1];
                            vp[0] = i;
                            String item = readJsonString(json, vp);
                            i = vp[0];
                            if (arr.length() > 0) {
                                arr.append(',');
                            }
                            arr.append(item);
                            continue;
                        }
                        if (ch == ',') {
                            i++;
                            continue;
                        }
                        int start = i;
                        while (i < n && json.charAt(i) != ',' && json.charAt(i) != ']') {
                            i++;
                        }
                        String item = json.substring(start, i).trim();
                        if (item.length() > 0) {
                            if (arr.length() > 0) {
                                arr.append(',');
                            }
                            arr.append(item);
                        }
                    }
                    out.put(key, arr.toString());
                } else {
                    int start = i;
                    while (i < n && json.charAt(i) != ',' && json.charAt(i) != '}') {
                        i++;
                    }
                    out.put(key, json.substring(start, i).trim());
                }
            } else {
                i++;
            }
        }
    }

    private static String readJsonString(String json, int[] pos) {
        int i = pos[0];
        if (i < json.length() && json.charAt(i) == '"') {
            i++;
        }
        StringBuilder sb = new StringBuilder();
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\') {
                i++;
                if (i >= json.length()) {
                    break;
                }
                char e = json.charAt(i);
                if (e == 'n') {
                    sb.append('\n');
                } else if (e == 'r') {
                    sb.append('\r');
                } else if (e == 't') {
                    sb.append('\t');
                } else if (e == 'u' && i + 4 < json.length()) {
                    try {
                        sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                        i += 4;
                    } catch (NumberFormatException ignore) {
                        // 그대로 진행
                    }
                } else {
                    sb.append(e);
                }
                i++;
                continue;
            }
            if (c == '"') {
                i++;
                break;
            }
            sb.append(c);
            i++;
        }
        pos[0] = i;
        return sb.toString();
    }

    /** "lat,lng;lat,lng" → List&lt;double[]&gt; */
    private static List<double[]> parsePoints(String raw) {
        List<double[]> out = new ArrayList<double[]>();
        if (raw == null || raw.trim().isEmpty()) {
            return out;
        }
        for (String item : raw.split(";")) {
            String t = item.trim();
            if (t.isEmpty()) {
                continue;
            }
            String[] f = t.split(",");
            if (f.length < 2) {
                throw new IllegalArgumentException("좌표 형식이 올바르지 않습니다: " + t);
            }
            try {
                out.add(new double[]{
                        Double.parseDouble(f[0].trim()),
                        Double.parseDouble(f[1].trim())
                });
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("좌표가 숫자가 아닙니다: " + t);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------

    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }

    private static String stripLeadingBrace(String json) {
        String s = json == null ? "{}" : json.trim();
        if (s.startsWith("{")) {
            s = s.substring(1);
        }
        return s;
    }

    private static boolean has(Map<String, String> body, String key) {
        return body.containsKey(key);
    }

    private static String strOf(Map<String, String> body, String key) {
        String v = body.get(key);
        return v == null ? "" : v;
    }

    private static long longOf(Map<String, String> body, String key) {
        String v = strOf(body, key).trim();
        if (v.isEmpty() || "null".equals(v)) {
            return 0L;
        }
        try {
            return Long.parseLong(v);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static long parseLong(String v) {
        if (v == null || v.trim().isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private static double doubleOf(Map<String, String> body, String key) {
        String v = strOf(body, key).trim();
        if (v.isEmpty() || "null".equals(v)) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** "2026-01-05" / "2026.01.05" → LocalDate (빈 값은 null). */
    private static LocalDate parseDate(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty() || "null".equals(s)) {
            return null;
        }
        s = s.replace('.', '-').replace('/', '-');
        if (s.length() == 10) {
            try {
                return LocalDate.parse(s);
            } catch (RuntimeException ignore) {
                // 아래에서 한 번 더 시도
            }
        }
        if (s.length() == 7) {
            try {
                return LocalDate.parse(s + "-01");
            } catch (RuntimeException ignore) {
                return null;
            }
        }
        return null;
    }

    private static String emptyToDefault(String v, String def) {
        return (v == null || v.trim().isEmpty()) ? def : v.trim();
    }

    private static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return "0";
        }
        return String.format(java.util.Locale.US, "%.6f", v);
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
