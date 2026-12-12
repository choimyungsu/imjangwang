package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.MetroFuturePoint;
import kr.salzip.imjangwang.model.MetroLine;
import kr.salzip.imjangwang.model.MetroPathPoint;
import kr.salzip.imjangwang.model.MetroRoute;
import kr.salzip.imjangwang.model.MetroStation;
import kr.salzip.imjangwang.model.MetroTransfer;
import kr.salzip.imjangwang.service.MetroService;
import kr.salzip.imjangwang.util.NetworkConfig;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 전철노선 관리 (관리자 전용).
 *
 * <pre>
 * GET  /admin/metro            목록
 * GET  /admin/metro/new        신규 등록 폼
 * GET  /admin/metro/edit?id=   수정 폼
 * POST /admin/metro/save       저장 (신규/수정)
 * POST /admin/metro/delete     삭제 (소프트)
 * POST /admin/metro/sort       순서 변경
 * POST /admin/metro/toggle     공개/비공개 전환
 * </pre>
 *
 * <p>노선은 10~100개까지 늘어날 예정이라 역 입력은 <b>줄 단위 텍스트</b>로 받습니다.
 * 엑셀에서 복사해 붙여넣거나 여러 줄을 한 번에 고칠 수 있습니다.</p>
 */
@WebServlet(name = "AdminMetroServlet", urlPatterns = {"/admin/metro/*"})
public class AdminMetroServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private static final String MENU = "metro";

    private final MetroService metroService = new MetroService();
    private final AdminLogDao logDao = new AdminLogDao();

    // 역 입력 형식 안내
    private static final String STATION_HELP =
            "한 줄에 한 역. 형식: 역코드|역이름|위도|경도|환승여부|예정여부|위치설명|환승정보";

    // ------------------------------------------------------------------
    //  GET
    // ------------------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/new".equals(path) || "/edit".equals(path)) {
            long id = longVal(req, "id", 0L);
            MetroLine line;
            List<MetroFuturePoint> futures;

            if (id > 0L) {
                line = metroService.findById(id);
                if (line == null) {
                    flashError(req, "노선을 찾을 수 없습니다.");
                    redirect(req, resp, "/admin/metro");
                    return;
                }
                futures = new ArrayList<MetroFuturePoint>();
                // 폼에는 라벨만 보여 주고, 좌표는 그대로 유지합니다.
                req.setAttribute("stationText", stationText(line));
                req.setAttribute("routesText", routesText(line));
                req.setAttribute("futureText", "");
            } else {
                line = new MetroLine();
                line.setActive(true);
                line.setColor("#0E7490");
                line.setBadge("노");
                line.setFutureAnchor("first");
                line.setSortOrder((int) metroService.countAll() * 10 + 10);
                req.setAttribute("stationText", "");
                req.setAttribute("routesText", "");
                req.setAttribute("futureText", "");
            }

            req.setAttribute("pageTitle", id > 0L ? "전철노선 수정" : "전철노선 등록");
            req.setAttribute("line", line);
            req.setAttribute("isEdit", id > 0L);
            req.setAttribute("stationHelp", STATION_HELP);
            adminRender(req, resp, "metro-form", MENU);
            return;
        }

        // 목록 (+ 카카오 지도 키 관리)
        List<MetroLine> lines = metroService.adminLines();
        req.setAttribute("pageTitle", "전철노선 관리");
        req.setAttribute("lines", lines);
        req.setAttribute("lineCount", lines.size());
        req.setAttribute("kakaoKey", NetworkConfig.kakaoJsKey());
        req.setAttribute("kakaoKeySource", NetworkConfig.configSource());
        adminRender(req, resp, "metro-list", MENU);
    }

    // ------------------------------------------------------------------
    //  POST
    // ------------------------------------------------------------------
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/save".equals(path)) {
            save(req, resp);
        } else if ("/delete".equals(path)) {
            delete(req, resp);
        } else if ("/sort".equals(path)) {
            sort(req, resp);
        } else if ("/toggle".equals(path)) {
            toggle(req, resp);
        } else if ("/kakao".equals(path)) {
            saveKakaoKey(req, resp);
        } else {
            redirect(req, resp, "/admin/metro");
        }
    }

    private void save(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "lineId", 0L);

        MetroLine form = new MetroLine();
        form.setLineId(id);
        form.setLineCode(str(req, "lineCode"));
        form.setLineName(str(req, "lineName"));
        form.setShortName(str(req, "shortName"));
        form.setBadge(str(req, "badge"));
        form.setColor(str(req, "color"));
        form.setColorDark(str(req, "colorDark"));
        form.setDescription(str(req, "description"));
        form.setStubDLat(doubleVal(req, "stubDLat", 0d));
        form.setStubDLng(doubleVal(req, "stubDLng", 0d));
        form.setDirLabelForward(str(req, "dirLabelForward"));
        form.setDirLabelBackward(str(req, "dirLabelBackward"));
        form.setFutureLabel(str(req, "futureLabel"));
        form.setFutureAnchor(str(req, "futureAnchor"));
        form.setSortOrder(intVal(req, "sortOrder", 0));
        form.setActive(bool(req, "isActive"));

        String stationText = str(req, "stationText");
        String routesText = str(req, "routesText");
        String futureText = str(req, "futureText");

        List<MetroStation> stations;
        List<MetroRoute> routes;
        List<MetroFuturePoint> futures;
        try {
            stations = parseStations(stationText);
            routes = parseRoutes(routesText, stations);
            futures = parseFuture(futureText);
        } catch (IllegalArgumentException e) {
            flashError(req, e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/metro/edit?id=" + id : "/admin/metro/new");
            return;
        }

        if (stations.size() < 2) {
            flashError(req, "역은 최소 2개 이상 입력해야 노선이 그려집니다. (현재 " + stations.size() + "개)");
            redirect(req, resp, id > 0L ? "/admin/metro/edit?id=" + id : "/admin/metro/new");
            return;
        }

        if (metroService.isCodeTaken(form.getLineCode(), id)) {
            flashError(req, "이미 사용 중인 노선 코드입니다: " + form.getLineCode());
            redirect(req, resp, id > 0L ? "/admin/metro/edit?id=" + id : "/admin/metro/new");
            return;
        }

        long savedId;
        try {
            savedId = metroService.save(form, stations, futures, routes);
        } catch (IllegalArgumentException e) {
            flashError(req, e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/metro/edit?id=" + id : "/admin/metro/new");
            return;
        } catch (RuntimeException e) {
            flashError(req, "저장 중 오류가 발생했습니다: " + e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/metro/edit?id=" + id : "/admin/metro/new");
            return;
        }

        logDao.write(adminId(req), id > 0L ? "UPDATE" : "CREATE", "METRO", savedId,
                (id > 0L ? "전철노선 수정: " : "전철노선 등록: ") + form.getLineName()
                        + " (역 " + stations.size() + "개"
                        + (routes.isEmpty() ? "" : ", 분기 " + routes.size() + "개") + ")",
                WebUtil.clientIp(req));

        flash(req, "노선이 저장되었습니다. (역 " + stations.size() + "개"
                + (routes.isEmpty() ? "" : ", 분기 " + routes.size() + "개") + ")");
        redirect(req, resp, "/admin/metro");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "lineId", 0L);
        MetroLine line = metroService.findById(id);
        if (line == null) {
            flashError(req, "노선을 찾을 수 없습니다.");
            redirect(req, resp, "/admin/metro");
            return;
        }
        metroService.delete(id);
        logDao.write(adminId(req), "DELETE", "METRO", id,
                "전철노선 삭제: " + line.getLineName(), WebUtil.clientIp(req));
        flash(req, "노선이 삭제되었습니다.");
        redirect(req, resp, "/admin/metro");
    }

    private void sort(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] ids = req.getParameterValues("sortIds");
        if (ids != null) {
            int fallback = 10;
            for (String s : ids) {
                try {
                    long id = Long.parseLong(s.trim());
                    MetroLine line = metroService.findById(id);
                    if (line != null) {
                        // 폼에서 입력한 순서(sortOrder_<id>)를 우선 사용하고,
                        // 값이 없으면 목록 순서대로 10씩 부여합니다.
                        int order = intVal(req, "sortOrder_" + id, fallback);
                        line.setSortOrder(order);
                        // 역 목록은 그대로 두고 노선 메타만 갱신합니다.
                        // (역을 다시 넣으면 역 ID 가 바뀌어 계통 정의가 CASCADE 로 지워집니다)
                        metroService.save(line, null, null);
                    }
                    fallback += 10;
                } catch (NumberFormatException ignore) {
                    // skip
                }
            }
            logDao.write(adminId(req), "UPDATE", "METRO", null, "전철노선 순서 변경",
                    WebUtil.clientIp(req));
            flash(req, "순서가 저장되었습니다.");
        }
        redirect(req, resp, "/admin/metro");
    }

    private void toggle(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "lineId", 0L);
        MetroLine line = metroService.findById(id);
        if (line == null) {
            flashError(req, "노선을 찾을 수 없습니다.");
            redirect(req, resp, "/admin/metro");
            return;
        }
        line.setActive(!line.isActive());
        // 역을 다시 넣지 않습니다 (계통 FK 보존)
        metroService.save(line, null, null);
        logDao.write(adminId(req), "UPDATE", "METRO", id,
                "전철노선 공개상태 변경: " + line.getLineName() + " → " + line.getActiveText(),
                WebUtil.clientIp(req));
        flash(req, "\"" + line.getLineName() + "\" 노선을 " + line.getActiveText() + " 상태로 바꿨습니다.");
        redirect(req, resp, "/admin/metro");
    }

    // ------------------------------------------------------------------
    //  카카오 지도 JavaScript 키 (지도 화면용)
    // ------------------------------------------------------------------
    /**
     * 카카오 지도 JavaScript 키를 저장합니다.
     *
     * <p>값은 DB({@code iw_site_config.network.kakao.javascript.key})에만 저장되고
     * 소스·WAR 에는 남지 않습니다. 저장 즉시 전 방문자의 지도 화면에 반영됩니다.</p>
     *
     * <p>{@code mode=clear} 이면 키를 삭제합니다.</p>
     */
    private void saveKakaoKey(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String mode = str(req, "mode");
        String key = str(req, "kakaoKey").trim();

        if ("clear".equals(mode)) {
            NetworkConfig.saveKakaoJsKey("");
            logDao.write(adminId(req), "DELETE", "CONFIG", null,
                    "카카오 지도 키 삭제 (/admin/metro)", WebUtil.clientIp(req));
            flash(req, "카카오 지도 키를 삭제했습니다. 지도 화면에서 키 입력창이 표시됩니다.");
            redirect(req, resp, "/admin/metro");
            return;
        }

        if (key.isEmpty()) {
            flashError(req, "카카오 JavaScript 키를 입력하세요.");
            redirect(req, resp, "/admin/metro");
            return;
        }
        if (key.length() < 20 || !key.matches("^[A-Za-z0-9_-]{20,80}$")) {
            flashError(req, "키 형식이 올바르지 않습니다. 카카오 Developers 의 JavaScript 키 전체를 붙여넣으세요.");
            redirect(req, resp, "/admin/metro");
            return;
        }

        NetworkConfig.saveKakaoJsKey(key);
        logDao.write(adminId(req), "UPDATE", "CONFIG", null,
                "카카오 지도 키 저장 (/admin/metro)", WebUtil.clientIp(req));
        flash(req, "카카오 지도 키를 저장했습니다. 지도 화면에 바로 반영됩니다.");
        redirect(req, resp, "/admin/metro");
    }

    // ------------------------------------------------------------------
    //  역 텍스트 파싱
    // ------------------------------------------------------------------

    /**
     * 역 텍스트를 파싱합니다.
     *
     * <pre>
     * 역코드|역이름|위도|경도|환승여부|예정여부|위치설명|환승정보
     * D01|대장지구|37.5452|126.7848|0|0|부천시 오정구 대장동|부천 대장지구(택지지구)#0E7490
     * </pre>
     *
     * <p>환승정보는 {@code 이름#색} 을 여러 개 쓸 때 {@code ;} 로 구분합니다.
     * 환승여부를 1 로 두면 환승역(큰 원)으로 그려집니다.</p>
     */
    private List<MetroStation> parseStations(String text) {
        List<MetroStation> out = new ArrayList<MetroStation>();
        if (text == null || text.trim().isEmpty()) {
            return out;
        }

        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        int lineNo = 0;
        int seq = 0;
        for (String raw : lines) {
            lineNo++;
            String row = raw.trim();
            if (row.isEmpty() || row.startsWith("#")) {
                continue;
            }

            String[] f = row.split("\\|", -1);
            if (f.length < 4) {
                throw new IllegalArgumentException(
                        lineNo + "번째 줄: 형식이 맞지 않습니다. (역코드|역이름|위도|경도|...) — " + row);
            }

            MetroStation st = new MetroStation();
            st.setStationCode(trim(f[0]));
            st.setStationName(trim(f[1]));

            if (st.getStationCode().isEmpty()) {
                st.setStationCode("S" + (seq + 1));
            }
            if (st.getStationName().isEmpty()) {
                throw new IllegalArgumentException(lineNo + "번째 줄: 역 이름이 비어 있습니다.");
            }

            double lat;
            double lng;
            try {
                lat = Double.parseDouble(trim(f[2]));
                lng = Double.parseDouble(trim(f[3]));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        lineNo + "번째 줄: 위도/경도가 숫자가 아닙니다. (" + trim(f[2]) + ", " + trim(f[3]) + ")");
            }
            if (lat < -90d || lat > 90d || lng < -180d || lng > 180d) {
                throw new IllegalArgumentException(lineNo + "번째 줄: 위도/경도 범위를 벗어났습니다.");
            }
            st.setLat(lat);
            st.setLng(lng);

            boolean isTransfer = f.length > 4 && isTrue(trim(f[4]));
            st.setTransfer(isTransfer);
            st.setFuture(f.length > 5 && isTrue(trim(f[5])));

            st.setAreaDesc(f.length > 6 ? trim(f[6]) : "");

            // 라벨 위치는 홀짝으로 자동 배치 (관리자가 신경 쓰지 않아도 되게)
            st.setLabelOffset((seq % 2 == 0) ? "-left-16 -top-2" : "left-7 -top-2");

            // 환승 정보
            if (f.length > 7 && !trim(f[7]).isEmpty()) {
                String[] items = f[7].split(";");
                int tOrder = 0;
                for (String item : items) {
                    String t = trim(item);
                    if (t.isEmpty()) {
                        continue;
                    }
                    String tName = t;
                    String tColor = "";
                    int hash = t.lastIndexOf('#');
                    if (hash > 0) {
                        tName = trim(t.substring(0, hash));
                        tColor = trim(t.substring(hash));
                    }
                    if (tName.isEmpty()) {
                        continue;
                    }
                    MetroTransfer tr = new MetroTransfer();
                    tr.setTransferName(tName);
                    tr.setTransferColor(tColor);
                    tr.setSortOrder(tOrder++);
                    st.getTransfers().add(tr);
                    st.setTransfer(true);
                }
            }

            if (isTransfer && st.getTransfers().isEmpty()) {
                // 환승여부만 켜고 정보가 없으면 역 이름으로 채워 둡니다.
                MetroTransfer tr = new MetroTransfer();
                tr.setTransferName(st.getStationName() + " 환승");
                tr.setTransferColor("");
                st.getTransfers().add(tr);
            }

            st.setSortOrder(seq);
            out.add(st);
            seq++;
        }
        return out;
    }

    /**
     * 장래 연장 점선 좌표 파싱.
     * 형식: {@code 위도오프셋|경도오프셋} 한 줄에 하나.
     */
    private List<MetroFuturePoint> parseFuture(String text) {
        List<MetroFuturePoint> out = new ArrayList<MetroFuturePoint>();
        if (text == null || text.trim().isEmpty()) {
            return out;
        }
        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        int seq = 0;
        for (String raw : lines) {
            String row = raw.trim();
            if (row.isEmpty() || row.startsWith("#")) {
                continue;
            }
            String[] f = row.split("\\|", -1);
            if (f.length < 2) {
                continue;
            }
            try {
                MetroFuturePoint p = new MetroFuturePoint();
                p.setDLat(Double.parseDouble(trim(f[0])));
                p.setDLng(Double.parseDouble(trim(f[1])));
                p.setPointIndex(seq++);
                out.add(p);
            } catch (NumberFormatException ignore) {
                // 잘못된 줄은 건너뜁니다.
            }
        }
        return out;
    }

    /** 저장된 노선을 다시 폼 텍스트로 만듭니다. */
    private String stationText(MetroLine line) {
        StringBuilder sb = new StringBuilder();
        for (MetroStation s : line.getStations()) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(s.getStationCode()).append('|')
              .append(s.getStationName()).append('|')
              .append(s.getLatText()).append('|')
              .append(s.getLngText()).append('|')
              .append(s.isTransfer() ? '1' : '0').append('|')
              .append(s.isFuture() ? '1' : '0').append('|')
              .append(s.getAreaDesc() == null ? "" : s.getAreaDesc()).append('|');

            StringBuilder tr = new StringBuilder();
            for (MetroTransfer t : s.getTransfers()) {
                if (tr.length() > 0) {
                    tr.append(';');
                }
                tr.append(t.getTransferName());
                String c = t.getTransferColor();
                if (c != null && !c.trim().isEmpty()) {
                    tr.append('#').append(c);
                }
            }
            sb.append(tr);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    //  운행 계통(분기) 텍스트 파싱
    // ------------------------------------------------------------------

    /**
     * 운행 계통 텍스트를 파싱합니다.
     *
     * <pre>
     * 계통코드|계통이름|역코드,역코드,역코드,...
     * a|인천공항~하남|D01,D02,D03
     * b|김포~하남|D00,D02,D03
     * </pre>
     *
     * <p>역은 <b>앞에서 입력한 역 목록의 역코드</b>로 지정합니다.
     * 계통을 비우면 단일 직선 노선(기존 방식)으로 그려집니다.
     * 같은 역을 여러 계통이 함께 지날 수 있습니다 (분기 합류역).</p>
     */
    private List<MetroRoute> parseRoutes(String text, List<MetroStation> stations) {
        List<MetroRoute> out = new ArrayList<MetroRoute>();
        if (text == null || text.trim().isEmpty()) {
            return out;
        }

        // 역코드 → 역 객체
        java.util.Map<String, MetroStation> byCode = new java.util.LinkedHashMap<String, MetroStation>();
        for (MetroStation s : stations) {
            byCode.put(s.getStationCode(), s);
        }

        String[] lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        int lineNo = 0;
        int seq = 0;
        for (String raw : lines) {
            lineNo++;
            String row = raw.trim();
            if (row.isEmpty() || row.startsWith("#")) {
                continue;
            }

            String[] f = row.split("\\|", -1);
            if (f.length < 3) {
                throw new IllegalArgumentException(
                        lineNo + "번째 계통 줄: 형식이 맞지 않습니다. (계통코드|계통이름|역코드,역코드,...) — " + row);
            }

            MetroRoute r = new MetroRoute();
            String code = trim(f[0]);
            r.setRouteCode(code.isEmpty() ? ("r" + (seq + 1)) : code);
            String name = trim(f[1]);
            r.setRouteName(name.isEmpty() ? r.getRouteCode() : name);
            if (f.length > 3) {
                r.setBadge(trim(f[3]));
            }
            r.setSortOrder(seq);
            r.setPrimary(seq == 0);

            String[] codes = trim(f[2]).split(",");
            for (String c : codes) {
                String cd = trim(c);
                if (cd.isEmpty()) {
                    continue;
                }
                MetroStation st = byCode.get(cd);
                if (st == null) {
                    throw new IllegalArgumentException(
                            lineNo + "번째 계통 줄: 알 수 없는 역코드입니다 — " + cd
                                    + " (역 목록에 있는 코드만 쓸 수 있습니다)");
                }
                r.getStations().add(st);
            }

            if (r.getStations().size() < 2) {
                throw new IllegalArgumentException(
                        lineNo + "번째 계통 줄: 역을 2개 이상 지정하세요. (현재 "
                                + r.getStations().size() + "개)");
            }

            out.add(r);
            seq++;
        }
        return out;
    }

    /** 저장된 계통을 다시 폼 텍스트로 만듭니다. */
    private String routesText(MetroLine line) {
        if (!line.isBranched()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (MetroRoute r : line.getRoutes()) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(r.getRouteCode()).append('|')
              .append(r.getRouteName()).append('|');

            List<MetroStation> sts = r.getStations();
            for (int i = 0; i < sts.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(sts.get(i).getStationCode());
            }
            if (r.getBadge() != null && !r.getBadge().trim().isEmpty()) {
                sb.append('|').append(r.getBadge());
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------
    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isTrue(String s) {
        return "1".equals(s) || "y".equalsIgnoreCase(s) || "true".equalsIgnoreCase(s)
                || "on".equalsIgnoreCase(s) || "예".equals(s);
    }

    private double doubleVal(HttpServletRequest req, String name, double def) {
        try {
            String v = req.getParameter(name);
            if (v == null || v.trim().isEmpty()) {
                return def;
            }
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
