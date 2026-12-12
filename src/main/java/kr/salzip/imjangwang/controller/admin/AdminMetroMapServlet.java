package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.MetroLine;
import kr.salzip.imjangwang.model.MetroRoute;
import kr.salzip.imjangwang.model.MetroStation;
import kr.salzip.imjangwang.service.MetroService;
import kr.salzip.imjangwang.util.NetworkConfig;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 전철노선 <b>지도 편집</b> 관리자 API.
 *
 * <p>전철노선보기(/network) 화면에서 관리자로 로그인한 경우에만 쓰입니다.
 * {@code /admin/*} 아래에 있으므로 {@code AdminAuthFilter}(관리자 세션)와
 * {@code CsrfFilter}(X-CSRF-Token) 가 자동으로 적용됩니다.</p>
 *
 * <pre>
 * GET  /admin/metro/map/lines              관리자용 노선 JSON (역 ID·계통 ID 포함)
 * POST /admin/metro/map/station/move       역 위치 이동      {stationId, lat, lng}
 * POST /admin/metro/map/station/rename     역 이름 변경      {stationId, name}
 * POST /admin/metro/map/station/area       위치 설명 변경    {stationId, area}
 * POST /admin/metro/map/station/create     지도에서 역 신규   {lineId, afterStationId, lat, lng, name}
 * POST /admin/metro/map/station/delete     역 삭제           {stationId}
 * POST /admin/metro/map/station/routes     계통 소속 지정    {stationId, routeIds:"1,2"}
 * POST /admin/metro/map/branch             분기 계통 만들기  {lineId, stationId, side}
 * POST /admin/metro/map/kakao              카카오 키 저장    {key} / {mode:"clear"}
 * </pre>
 *
 * <p>응답은 모두 JSON 입니다. 실패 시 {@code {"ok":false,"error":"..."}} 를
 * HTTP 200 과 함께 돌려주어 화면이 메시지만 표시하도록 합니다.</p>
 */
@WebServlet(name = "AdminMetroMapServlet", urlPatterns = {"/admin/metro/map/*"})
public class AdminMetroMapServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final MetroService metroService = new MetroService();
    private final AdminLogDao logDao = new AdminLogDao();

    // ------------------------------------------------------------------
    //  GET — 관리자용 노선 JSON
    // ------------------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/lines".equals(path) || "/".equals(path) || "".equals(path)) {
            String json;
            try {
                json = metroService.adminLinesJson();
            } catch (RuntimeException e) {
                writeJson(resp, 500, "{\"ok\":false,\"error\":" + quote("노선을 불러오지 못했습니다: "
                        + e.getMessage()) + "}");
                return;
            }
            writeJson(resp, 200, "{\"ok\":true," + stripLeadingBrace(json));
            return;
        }

        writeJson(resp, 404, "{\"ok\":false,\"error\":\"알 수 없는 요청입니다.\"}");
    }

    /** adminLinesJson() 의 첫 '{' 를 떼고 "ok":true 와 이어 붙이기 위한 헬퍼. */
    private static String stripLeadingBrace(String json) {
        String s = json == null ? "{}" : json.trim();
        if (s.startsWith("{")) {
            s = s.substring(1);
        }
        return s;
    }

    // ------------------------------------------------------------------
    //  POST — 역 단위 편집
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
            if ("/station/move".equals(path)) {
                long sid = longOf(body, "stationId");
                double lat = doubleOf(body, "lat");
                double lng = doubleOf(body, "lng");

                MetroStation st = requireStation(sid);
                metroService.moveStation(sid, lat, lng);

                logDao.write(adminId(req), "UPDATE", "METRO_STATION", Long.valueOf(sid),
                        "지도에서 역 위치 변경: " + st.getStationName()
                                + " → " + fmt(lat) + ", " + fmt(lng), WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + sid
                        + ",\"lat\":" + fmt(lat) + ",\"lng\":" + fmt(lng) + "}");
                return;
            }

            if ("/station/rename".equals(path)) {
                long sid = longOf(body, "stationId");
                String name = strOf(body, "name");

                MetroStation before = requireStation(sid);
                String oldName = before.getStationName();
                MetroStation after = metroService.renameStation(sid, name);

                logDao.write(adminId(req), "UPDATE", "METRO_STATION", Long.valueOf(sid),
                        "역 이름 변경: " + oldName + " → " + after.getStationName(), WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + sid
                        + ",\"name\":" + quote(after.getStationName())
                        + ",\"displayName\":" + quote(after.getDisplayNameOrBuilt()) + "}");
                return;
            }

            if ("/station/area".equals(path)) {
                long sid = longOf(body, "stationId");
                requireStation(sid);
                metroService.setStationArea(sid, strOf(body, "area"));
                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + sid + "}");
                return;
            }

            if ("/station/create".equals(path)) {
                long lineId = longOf(body, "lineId");
                long afterId = longOf(body, "afterStationId");
                double lat = doubleOf(body, "lat");
                double lng = doubleOf(body, "lng");
                String name = strOf(body, "name");

                MetroStation st = metroService.createStation(lineId, afterId, lat, lng, name);

                logDao.write(adminId(req), "CREATE", "METRO_STATION", Long.valueOf(st.getStationId()),
                        "지도에서 역 신규 생성: " + st.getStationCode() + " " + st.getStationName()
                                + " (" + fmt(lat) + ", " + fmt(lng) + ")", WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + st.getStationId()
                        + ",\"code\":" + quote(st.getStationCode())
                        + ",\"name\":" + quote(st.getStationName())
                        + ",\"lat\":" + fmt(st.getLat())
                        + ",\"lng\":" + fmt(st.getLng()) + "}");
                return;
            }

            if ("/station/delete".equals(path)) {
                long sid = longOf(body, "stationId");
                MetroStation st = requireStation(sid);

                metroService.deleteStation(sid);

                logDao.write(adminId(req), "DELETE", "METRO_STATION", Long.valueOf(sid),
                        "지도에서 역 삭제: " + st.getStationCode() + " " + st.getStationName(),
                        WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + sid + "}");
                return;
            }

            if ("/station/routes".equals(path)) {
                long sid = longOf(body, "stationId");
                requireStation(sid);

                List<Long> ids = parseIdList(strOf(body, "routeIds"));
                metroService.setStationRoutes(sid, ids);

                List<Long> after = metroService.stationRouteIds(sid);

                logDao.write(adminId(req), "UPDATE", "METRO_STATION", Long.valueOf(sid),
                        "역 계통(분기) 소속 지정: 계통 " + after.size() + "개 " + after,
                        WebUtil.clientIp(req));

                StringBuilder arr = new StringBuilder("[");
                for (int i = 0; i < after.size(); i++) {
                    if (i > 0) {
                        arr.append(',');
                    }
                    arr.append(after.get(i));
                }
                arr.append(']');

                writeJson(resp, 200, "{\"ok\":true,\"stationId\":" + sid
                        + ",\"routeIds\":" + arr + ",\"merge\":" + (after.size() > 1) + "}");
                return;
            }

            if ("/line/create".equals(path)) {
                String name = strOf(body, "name").trim();
                String color = strOf(body, "color").trim();
                String colorDark = strOf(body, "colorDark").trim();
                List<MetroStation> stations = parseCreatedStations(strOf(body, "stations"));

                MetroLine created = metroService.createLineFromMap(name, color, colorDark, stations);

                logDao.write(adminId(req), "CREATE", "METRO", Long.valueOf(created.getLineId()),
                        "지도에서 노선 신규 생성: " + created.getLineName()
                                + " (" + stations.size() + "역, 코드 " + created.getLineCode() + ")",
                        WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"lineId\":" + created.getLineId()
                        + ",\"code\":" + quote(created.getLineCode())
                        + ",\"name\":" + quote(created.getLineName())
                        + ",\"stations\":" + stations.size() + "}");
                return;
            }

            if ("/segment/points".equals(path)) {
                long lineId = longOf(body, "lineId");
                int segIdx = (int) longOf(body, "segmentIndex");
                List<double[]> pts = parsePoints(strOf(body, "points"));

                int saved = metroService.saveSegmentPoints(lineId, segIdx, pts);

                MetroLine target = metroService.findById(lineId);
                logDao.write(adminId(req), "UPDATE", "METRO", Long.valueOf(lineId),
                        "선로 구간 조정: " + (target == null ? ("#" + lineId) : target.getLineName())
                                + " " + (segIdx + 1) + "번째 구간 → 조정점 " + saved + "개",
                        WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"lineId\":" + lineId
                        + ",\"segmentIndex\":" + segIdx + ",\"count\":" + saved + "}");
                return;
            }

            if ("/branch".equals(path)) {
                long lineId = longOf(body, "lineId");
                long sid = longOf(body, "stationId");
                String side = strOf(body, "side");

                MetroRoute r = metroService.createBranchRoute(lineId, sid, side);

                logDao.write(adminId(req), "CREATE", "METRO_ROUTE", Long.valueOf(r.getRouteId()),
                        "분기 계통 생성: " + r.getRouteCode() + " " + r.getRouteName()
                                + " (" + r.getStationCount() + "역)", WebUtil.clientIp(req));

                writeJson(resp, 200, "{\"ok\":true,\"rid\":" + r.getRouteId()
                        + ",\"code\":" + quote(r.getRouteCode())
                        + ",\"name\":" + quote(r.getRouteName())
                        + ",\"stations\":" + r.getStationCount() + "}");
                return;
            }

            if ("/kakao".equals(path)) {
                saveKakao(req, body, resp);
                return;
            }

            writeJson(resp, 404, "{\"ok\":false,\"error\":\"알 수 없는 요청입니다.\"}");
        } catch (IllegalArgumentException e) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":" + quote(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            writeJson(resp, 500, "{\"ok\":false,\"error\":" + quote("처리 중 오류: " + e.getMessage()) + "}");
        }
    }

    // ------------------------------------------------------------------
    //  카카오 키 저장
    // ------------------------------------------------------------------
    private void saveKakao(HttpServletRequest req, Map<String, String> body, HttpServletResponse resp)
            throws IOException {
        String mode = strOf(body, "mode").trim();
        String key = strOf(body, "key").trim();

        if ("clear".equalsIgnoreCase(mode)) {
            NetworkConfig.saveKakaoJsKey("");
            logDao.write(adminId(req), "DELETE", "CONFIG", null,
                    "카카오 지도 키 삭제", WebUtil.clientIp(req));
            writeJson(resp, 200, "{\"ok\":true,\"saved\":false}");
            return;
        }

        if (key.length() < 20) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"JavaScript 키가 너무 짧습니다. 카카오 콘솔의 JavaScript 키 전체를 붙여넣으세요.\"}");
            return;
        }
        if (!key.matches("^[A-Za-z0-9_-]{20,80}$")) {
            writeJson(resp, 200, "{\"ok\":false,\"error\":\"키 형식이 올바르지 않습니다. (영문·숫자·-·_ 20~80자)\"}");
            return;
        }

        NetworkConfig.saveKakaoJsKey(key);

        logDao.write(adminId(req), "UPDATE", "CONFIG", null,
                "카카오 지도 키 저장 (지도 관리자 화면)", WebUtil.clientIp(req));

        writeJson(resp, 200, "{\"ok\":true,\"saved\":true,\"masked\":" + quote(mask(key)) + "}");
    }

    private static String mask(String key) {
        if (key == null || key.length() < 12) {
            return "****";
        }
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }

    // ------------------------------------------------------------------
    //  요청 파싱 (JSON · 폼 모두 지원)
    // ------------------------------------------------------------------
    /**
     * 본문을 키-값 맵으로 읽습니다.
     *
     * <p>화면은 JSON 을 보내지만, 폼(form-urlencoded)으로도 호출할 수 있게
     * 둘 다 처리합니다. 중첩 객체는 쓰지 않습니다(평면 구조만).</p>
     */
    private Map<String, String> readBody(HttpServletRequest req) throws IOException {
        Map<String, String> out = new LinkedHashMap<String, String>();

        String contentType = req.getContentType();
        boolean json = contentType != null
                && contentType.toLowerCase().indexOf("application/json") >= 0;

        if (!json) {
            // 폼 파라미터 (getParameter 는 인코딩 필터가 처리)
            for (Object k : req.getParameterMap().keySet()) {
                String name = String.valueOf(k);
                out.put(name, str(req, name));
            }
            return out;
        }

        StringBuilder sb = new StringBuilder();
        BufferedReader reader = req.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        parseFlatJson(sb.toString(), out);
        return out;
    }

    /** 평면 JSON 객체를 맵으로 파싱합니다. (문자열·숫자·true/false/null·배열은 문자열로) */
    private static void parseFlatJson(String json, Map<String, String> out) {
        if (json == null) {
            return;
        }
        int i = 0;
        int n = json.length();
        while (i < n && json.charAt(i) != '{') {
            i++;
        }
        i++;

        while (i < n) {
            char c = json.charAt(i);
            if (c == '}' || c == ',') {
                i++;
                continue;
            }
            if (c == '"') {
                int[] pos = new int[1];
                pos[0] = i;
                String key = readJsonString(json, pos);
                i = pos[0];
                while (i < n && json.charAt(i) != ':') {
                    i++;
                }
                i++;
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
                    // 배열은 "a,b,c" 문자열로 눌러 담습니다.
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

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------
    /**
     * 선로 조정점 목록을 파싱합니다.
     *
     * <p>형식: {@code 위도,경도;위도,경도} (빈 문자열이면 직선으로 되돌립니다)</p>
     */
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
                throw new IllegalArgumentException("조정점 형식이 올바르지 않습니다: " + t);
            }
            double lat;
            double lng;
            try {
                lat = Double.parseDouble(f[0].trim());
                lng = Double.parseDouble(f[1].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("조정점 좌표가 숫자가 아닙니다: " + t);
            }
            out.add(new double[]{lat, lng});
        }
        return out;
    }

    /**
     * 지도에서 그린 역 목록을 파싱합니다.
     *
     * <p>형식: {@code 이름@위도@경도} 를 {@code ;} 로 구분.<br>
     * 예: {@code 대장지구@37.5455@126.7830;부천종합운동장@37.5350@126.7930}</p>
     */
    private static List<MetroStation> parseCreatedStations(String raw) {
        List<MetroStation> out = new ArrayList<MetroStation>();
        if (raw == null || raw.trim().isEmpty()) {
            return out;
        }

        String[] rows = raw.split(";");
        int idx = 0;
        for (String row : rows) {
            String r = row.trim();
            if (r.isEmpty()) {
                continue;
            }
            String[] f = r.split("@", -1);
            if (f.length < 3) {
                throw new IllegalArgumentException("역 형식이 올바르지 않습니다: " + r);
            }
            String nm = f[0].trim();
            double lat;
            double lng;
            try {
                lat = Double.parseDouble(f[1].trim());
                lng = Double.parseDouble(f[2].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("역 좌표가 숫자가 아닙니다: " + r);
            }
            if (lat < -90d || lat > 90d || lng < -180d || lng > 180d) {
                throw new IllegalArgumentException("역 좌표 범위를 벗어났습니다: " + r);
            }

            MetroStation st = new MetroStation();
            st.setStationCode("N" + (idx + 1));
            st.setStationName(nm.isEmpty() ? ("새 역 " + (idx + 1)) : nm);
            st.setLat(lat);
            st.setLng(lng);
            st.setSortOrder(idx);
            st.setTransfer(false);
            st.setFuture(false);
            st.setAreaDesc("지도에서 관리자가 지정한 정거장");
            out.add(st);
            idx++;
        }
        return out;
    }

    private MetroStation requireStation(long stationId) {
        if (stationId <= 0L) {
            throw new IllegalArgumentException("역을 지정하세요.");
        }
        MetroStation st = metroService.findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        return st;
    }

    private static List<Long> parseIdList(String raw) {
        List<Long> out = new ArrayList<Long>();
        if (raw == null || raw.trim().isEmpty()) {
            return out;
        }
        for (String part : raw.split("[,\\s]+")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                long v = Long.parseLong(t);
                if (v > 0L && !out.contains(Long.valueOf(v))) {
                    out.add(Long.valueOf(v));
                }
            } catch (NumberFormatException ignore) {
                // 건너뜁니다.
            }
        }
        return out;
    }

    private static String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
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

    private static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return "0";
        }
        return String.format(java.util.Locale.US, "%.6f", v);
    }

    private static String quote(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '<':
                    sb.append("\\u003C");
                    break;
                case '>':
                    sb.append("\\u003E");
                    break;
                case '&':
                    sb.append("\\u0026");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static void writeJson(HttpServletResponse resp, int status, String json)
            throws IOException {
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
