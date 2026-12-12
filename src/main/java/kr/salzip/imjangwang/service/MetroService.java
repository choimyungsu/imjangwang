package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.MetroDao;
import kr.salzip.imjangwang.model.MetroFuturePoint;
import kr.salzip.imjangwang.model.MetroLine;
import kr.salzip.imjangwang.model.MetroPathPoint;
import kr.salzip.imjangwang.model.MetroRoute;
import kr.salzip.imjangwang.model.MetroStation;
import kr.salzip.imjangwang.model.MetroTransfer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 전철노선 비즈니스 로직.
 *
 * <ul>
 *   <li>공개 화면(/network)용: 공개 노선만, 화면이 바로 쓸 수 있는 형태로 조립</li>
 *   <li>관리자용: 등록·수정·삭제(소프트)·정렬</li>
 * </ul>
 */
public class MetroService {

    /** 화면 기본값: 노선이 없을 때 사용할 지도 중심 (대장지구 ~ 홍대입구 중간). */
    public static final double DEFAULT_CENTER_LAT = 37.5455;
    public static final double DEFAULT_CENTER_LNG = 126.8560;

    /**
     * 화면(JS)의 {@code LNG_SCALE} 과 반드시 같은 값이어야 합니다.
     * 경도를 위도와 같은 거리 단위로 눌러 주는 고정 계수입니다.
     */
    private static final double LNG_SCALE = Math.cos(37.62 * Math.PI / 180d);

    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{1,58}[a-z0-9]$");
    private static final Pattern COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final MetroDao dao = new MetroDao();

    // ------------------------------------------------------------------
    //  공개 조회
    // ------------------------------------------------------------------

    /** 공개 노선 전체 (정렬 순). */
    public List<MetroLine> publicLines() {
        return dao.findAll(false);
    }

    /**
     * 공개 노선을 화면용 JSON 으로 만듭니다.
     *
     * <p>구조는 기존 HTML 의 BASE_LINE_CONFIGS 와 동일합니다.
     * 다만 {@code mids} 는 절대좌표 배열에서 <b>구간 상대좌표</b>로 변환해 넣습니다.
     * 화면의 toSegmentCurve() 가 요구하는 형식입니다.</p>
     */
    public String publicLinesJson(long[] onlyLineIds) {
        List<MetroLine> lines = dao.findAll(false);

        Set<Long> allow = null;
        if (onlyLineIds != null && onlyLineIds.length > 0) {
            allow = new HashSet<Long>();
            for (long id : onlyLineIds) {
                allow.add(id);
            }
        }

        StringBuilder sb = new StringBuilder(4096);
        sb.append("{\"lines\":[");

        boolean first = true;
        for (MetroLine line : lines) {
            if (allow != null && !allow.contains(line.getLineId())) {
                continue;
            }
            if (!first) {
                sb.append(',');
            }
            first = false;
            appendLine(sb, line);
        }

        sb.append("],\"total\":").append(lines.size());
        sb.append(",\"center\":{\"lat\":").append(DEFAULT_CENTER_LAT)
                .append(",\"lng\":").append(DEFAULT_CENTER_LNG).append('}');
        sb.append('}');
        return sb.toString();
    }

    private void appendLine(StringBuilder sb, MetroLine line) {
        appendLine(sb, line, false);
    }

    /**
     * 노선 1개를 JSON 으로 씁니다.
     *
     * @param withIds true 면 지도 편집에 필요한 DB 식별자(sid/rid)를 함께 넣습니다.
     */
    private void appendLine(StringBuilder sb, MetroLine line, final boolean withIds) {
        sb.append('{');
        field(sb, "id", line.getLineCode()).append(',');
        field(sb, "dbId", String.valueOf(line.getLineId())).append(',');
        sb.append("\"active\":").append(line.isActive()).append(',');
        field(sb, "label", line.getLineName()).append(',');
        field(sb, "shortLabel", line.getShortNameOrName()).append(',');
        field(sb, "badge", line.getBadgeOrFirst()).append(',');
        field(sb, "color", line.getColor()).append(',');
        field(sb, "colorDark", line.getColorDark()).append(',');

        sb.append("\"stub\":{\"dLat\":").append(num(line.getStubDLat()))
                .append(",\"dLng\":").append(num(line.getStubDLng())).append("},");

        sb.append("\"dirLabels\":{");
        sb.append("\"1\":").append(quote(line.getForwardLabelOrDefault())).append(',');
        sb.append("\"-1\":").append(quote(line.getBackwardLabelOrDefault()));
        sb.append("},");

        // 장래 연장
        List<MetroFuturePoint> future = dao.findFuturePoints(line.getLineId());
        if (line.isHasFuture() && future.size() >= 2) {
            sb.append("\"future\":{");
            field(sb, "label", line.getFutureLabel()).append(',');
            field(sb, "anchor", line.getFutureAnchor()).append(',');
            sb.append("\"offsets\":[");
            for (int i = 0; i < future.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                MetroFuturePoint p = future.get(i);
                sb.append('[').append(num(p.getDLat())).append(',').append(num(p.getDLng())).append(']');
            }
            sb.append("]},");
        } else {
            sb.append("\"future\":null,");
        }

        // 역
        sb.append("\"stations\":[");
        List<MetroStation> stations = line.getStations();
        for (int i = 0; i < stations.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendStation(sb, line, stations.get(i), i, withIds);
        }
        sb.append("],");

        // 구간 곡선 제어점 — 상대좌표(t, perp)
        sb.append("\"mids\":[");
        for (int seg = 0; seg < stations.size() - 1; seg++) {
            if (seg > 0) {
                sb.append(',');
            }
            appendSegmentMids(sb, stations.get(seg), stations.get(seg + 1));
        }
        sb.append("],");

        // 역명 라벨 오프셋
        sb.append("\"labelOffsets\":[");
        for (int i = 0; i < stations.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            String off = stations.get(i).getLabelOffset();
            if (off == null || off.trim().isEmpty()) {
                off = (i % 2 == 0) ? "-left-16 -top-2" : "left-7 -top-2";
            }
            sb.append(quote(off));
        }
        sb.append(']').append(',');

        // 운행 계통(분기) — 없으면 null. Y자 노선 지원.
        appendRoutes(sb, line, withIds);

        sb.append('}');
    }

    /**
     * 운행 계통(분기)을 JSON 으로 씁니다.
     *
     * <p>역은 노선 전체 목록({@code stations})의 <b>인덱스</b>로 가리킵니다.
     * 그래야 화면이 역 마커를 한 번만 만들고 여러 계통이 공유할 수 있습니다.
     * 구간 곡선(mids)은 계통의 연속된 두 역이 원본 목록에서도 연속일 때만
     * 넘겨주고, 아니면 빈 배열을 주어 화면이 역 좌표만으로 곡선을 만듭니다.</p>
     */
    private void appendRoutes(StringBuilder sb, MetroLine line) {
        appendRoutes(sb, line, false);
    }

    private void appendRoutes(StringBuilder sb, MetroLine line, boolean withIds) {
        List<MetroRoute> routes = line.getRoutes();
        if (routes == null || routes.isEmpty()) {
            sb.append("\"routes\":null");
            return;
        }

        List<MetroStation> all = line.getStations();
        sb.append("\"routes\":[");
        for (int i = 0; i < routes.size(); i++) {
            MetroRoute r = routes.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append('{');
            if (withIds) {
                sb.append("\"rid\":").append(r.getRouteId()).append(',');
            }
            field(sb, "code", r.getRouteCode()).append(',');
            field(sb, "name", r.getNameOrCode()).append(',');
            field(sb, "badge", r.getBadge() == null ? "" : r.getBadge()).append(',');
            sb.append("\"primary\":").append(r.isPrimary()).append(',');

            List<MetroStation> rs = r.getStations();

            sb.append("\"stations\":[");
            for (int j = 0; j < rs.size(); j++) {
                if (j > 0) {
                    sb.append(',');
                }
                sb.append(all.indexOf(rs.get(j)));
            }
            sb.append("],\"mids\":[");

            for (int seg = 0; seg < rs.size() - 1; seg++) {
                if (seg > 0) {
                    sb.append(',');
                }
                MetroStation a = rs.get(seg);
                MetroStation b = rs.get(seg + 1);
                int ia = all.indexOf(a);
                int ib = all.indexOf(b);
                if (ia >= 0 && ib == ia + 1) {
                    appendSegmentMids(sb, a, b);
                } else {
                    // 원본 목록에서 연속하지 않는 구간 → 화면이 역 좌표로 곡선 생성
                    sb.append("[]");
                }
            }
            sb.append("]}");
        }
        sb.append(']');
    }

    private void appendStation(StringBuilder sb, MetroLine line, MetroStation st, int idx) {
        appendStation(sb, line, st, idx, false);
    }

    private void appendStation(StringBuilder sb, MetroLine line, MetroStation st, int idx,
                               boolean withIds) {
        sb.append('{');
        field(sb, "id", "s" + idx).append(',');
        if (withIds) {
            sb.append("\"sid\":").append(st.getStationId()).append(',');
            // 이 역이 속한 계통 ID 목록 — 지도에서 분기(합쳐짐) 지정에 씁니다.
            sb.append("\"routeIds\":[");
            List<MetroRoute> allRoutes = line.getRoutes();
            boolean firstRoute = true;
            if (allRoutes != null) {
                for (int k = 0; k < allRoutes.size(); k++) {
                    MetroRoute r = allRoutes.get(k);
                    List<MetroStation> owned = r.getStations();
                    for (int m = 0; m < owned.size(); m++) {
                        if (owned.get(m).getStationId() == st.getStationId()) {
                            if (!firstRoute) {
                                sb.append(',');
                            }
                            sb.append(r.getRouteId());
                            firstRoute = false;
                            break;
                        }
                    }
                }
            }
            sb.append("],");
        }
        field(sb, "code", st.getStationCode()).append(',');
        field(sb, "name", st.getStationName()).append(',');
        field(sb, "displayName", st.getDisplayNameOrBuilt()).append(',');
        sb.append("\"lat\":").append(num(st.getLat())).append(',');
        sb.append("\"lng\":").append(num(st.getLng())).append(',');
        sb.append("\"isTransfer\":").append(st.isTransfer()).append(',');
        sb.append("\"isFuture\":").append(st.isFuture()).append(',');

        sb.append("\"transfers\":[");
        List<MetroTransfer> trs = st.getTransfers();
        for (int i = 0; i < trs.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            MetroTransfer t = trs.get(i);
            sb.append('{');
            field(sb, "name", t.getTransferName()).append(',');
            String c = t.getTransferColor();
            field(sb, "color", (c == null || c.trim().isEmpty()) ? line.getColor() : c);
            sb.append('}');
        }
        sb.append("],");

        field(sb, "area", st.getAreaDesc() == null ? "" : st.getAreaDesc());
        sb.append('}');
    }

    /**
     * 구간 곡선 제어점을 상대좌표로 변환합니다.
     *
     * <p>화면의 toSegmentCurve() 와 같은 정의:
     * 구간 A→B 에서 t 는 A 기준 진행률, perp 는 진행방향 왼쪽 수직 오프셋(위도 단위)입니다.</p>
     */
    private void appendSegmentMids(StringBuilder sb, MetroStation a, MetroStation b) {
        sb.append('[');

        List<MetroPathPoint> pts = a.getPathPoints();
        if (pts == null || pts.isEmpty()) {
            // 배열 원소 개수를 맞춰야 하므로 빈 배열이라도 반드시 내보냅니다.
            sb.append(']');
            return;
        }

        // 화면의 toXY() 와 동일한 평면 좌표계: x = lng * LNG_SCALE, y = lat
        double ax = a.getLng() * LNG_SCALE;
        double ay = a.getLat();
        double vx = b.getLng() * LNG_SCALE - ax;
        double vy = b.getLat() - ay;
        double len = Math.hypot(vx, vy);

        if (len < 1e-12) {
            sb.append(']');
            return;
        }

        double ux = vx / len;
        double uy = vy / len;

        for (int i = 0; i < pts.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            MetroPathPoint p = pts.get(i);
            double dx = p.getLng() * LNG_SCALE - ax;
            double dy = p.getLat() - ay;

            // t: A 기준 진행률(0~1), perp: 진행방향 왼쪽 수직 거리(위도 단위)
            double t = (dx * ux + dy * uy) / len;
            double perp = -dx * uy + dy * ux;

            sb.append("{\"t\":").append(num(round(t))).append(",\"perp\":").append(num(round(perp))).append('}');
        }
        sb.append(']');
    }

    private static double round(double v) {
        return Math.round(v * 1e6) / 1e6;
    }

    // ------------------------------------------------------------------
    //  관리자
    // ------------------------------------------------------------------

    public List<MetroLine> adminLines() {
        return dao.findAll(true);
    }

    public MetroLine findById(long lineId) {
        return dao.findById(lineId);
    }

    /**
     * 관리자가 <b>지도에서 직접 그린 노선</b>을 DB 에 저장합니다.
     *
     * <p>노선 코드는 이름에서 자동 생성하고, 이미 쓰이면 {@code -2}, {@code -3} 을 붙여
     * 유일한 값을 만듭니다. 정렬 순서는 기존 노선 맨 뒤로 보냅니다.</p>
     *
     * @param name     노선 이름 (화면에서 입력)
     * @param color    대표색 #RRGGBB (없으면 기본색)
     * @param colorDark 진한 색 (없으면 자동)
     * @param stations 지도에서 찍은 역 목록 (2개 이상)
     * @return 저장된 노선 (lineId 포함)
     */
    public MetroLine createLineFromMap(String name, String color, String colorDark,
                                       List<MetroStation> stations) {
        if (stations == null || stations.size() < 2) {
            throw new IllegalArgumentException("노선을 만들려면 역이 2개 이상 필요합니다.");
        }

        String nm = trim(name);
        if (nm.isEmpty()) {
            nm = "지도 노선";
        }
        if (nm.length() > 60) {
            nm = nm.substring(0, 60);
        }

        // 1) 유일한 노선 코드
        String base = slugify(nm);
        String code = base;
        int seq = 1;
        while (isCodeTaken(code, 0L)) {
            seq++;
            if (seq > 900) {
                code = "line-" + (System.currentTimeMillis() % 100000000L);
                break;
            }
            code = base + "-" + seq;
        }

        MetroLine line = new MetroLine();
        line.setLineCode(code);
        line.setLineName(nm);
        line.setShortName(nm.length() > 10 ? nm.substring(0, 10) : nm);
        line.setBadge(nm.substring(0, 1));
        line.setColor(trim(color).isEmpty() ? "#0E7490" : trim(color).trim());
        line.setColorDark(trim(colorDark).trim());
        line.setDescription("지도에서 관리자가 직접 그린 노선");
        line.setFutureAnchor("first");
        line.setSortOrder(nextSortOrder());
        line.setActive(true);

        for (int i = 0; i < stations.size(); i++) {
            MetroStation st = stations.get(i);
            st.setStationCode("N" + (i + 1));
            st.setSortOrder(i);
            if (st.getStationName() == null || st.getStationName().trim().isEmpty()) {
                st.setStationName("새 역 " + (i + 1));
            }
            if (st.getLabelOffset() == null || st.getLabelOffset().trim().isEmpty()) {
                st.setLabelOffset((i % 2 == 0) ? "-left-16 -top-2" : "left-7 -top-2");
            }
        }

        long lineId = save(line, stations, null, null);
        line.setLineId(lineId);
        line.setStations(stations);
        return line;
    }

    /** 기존 노선 맨 뒤에 붙는 정렬 순서. */
    private int nextSortOrder() {
        int max = 0;
        List<MetroLine> all = dao.findAll(true);
        if (all != null) {
            for (MetroLine l : all) {
                if (l.getSortOrder() > max) {
                    max = l.getSortOrder();
                }
            }
        }
        return max + 10;
    }

    /** 역 1개 조회 (지도 편집용). */
    public MetroStation findStation(long stationId) {
        return dao.findStation(stationId);
    }

    public long countAll() {
        return dao.countAll(true);
    }

    /**
     * 저장 (신규/수정). 역·환승·구간제어점·연장좌표도 함께 교체합니다.
     *
     * <p>{@code futures} 가 <b>null</b> 이면 장래 연장 좌표는 건드리지 않습니다.
     * (순서 변경·공개 전환처럼 노선 메타만 고치는 경우에 사용)</p>
     *
     * @return 저장된 노선 ID
     */
    public long save(MetroLine line, List<MetroStation> stations, List<MetroFuturePoint> futures) {
        return save(line, stations, futures, null);
    }

    /**
     * 저장 (신규/수정) — 운행 계통(분기) 포함.
     *
     * <p>{@code routes} 가 <b>null</b> 이면 계통 테이블은 건드리지 않습니다.
     * 빈 목록이면 모든 계통을 지워 단일 직선 노선으로 되돌립니다.</p>
     *
     * @return 저장된 노선 ID
     */
    public long save(MetroLine line, List<MetroStation> stations,
                     List<MetroFuturePoint> futures, List<MetroRoute> routes) {
        normalize(line);

        long lineId;
        if (line.getLineId() > 0L) {
            dao.update(line);
            lineId = line.getLineId();
        } else {
            lineId = dao.insert(line);
            line.setLineId(lineId);
        }

        if (stations != null) {
            dao.replaceStations(lineId, stations);
        }
        if (futures != null) {
            dao.replaceFuturePoints(lineId, futures);
        }
        if (routes != null) {
            // 역 ID 가 확정된 뒤에 계통을 저장해야 합니다.
            dao.replaceRoutes(lineId, routes);
        }
        return lineId;
    }

    /** 소프트 삭제. */
    public void delete(long lineId) {
        dao.softDelete(lineId);
    }

    /** line_code 중복 여부. */
    public boolean isCodeTaken(String code, long excludeLineId) {
        return dao.existsCode(code, excludeLineId);
    }

    /**
     * 입력값을 저장 가능한 형태로 다듬고 검증합니다.
     *
     * @throws IllegalArgumentException 검증 실패 시 (Servlet 이 flashError 로 표시)
     */
    public void normalize(MetroLine line) {
        String code = trim(line.getLineCode());
        if (code.isEmpty()) {
            code = slugify(trim(line.getLineName()));
        }
        if (code.isEmpty() || !CODE_PATTERN.matcher(code).matches()) {
            throw new IllegalArgumentException(
                    "노선 코드는 영문 소문자·숫자·하이픈 3~60자로 입력하세요. (예: daegang-hongdae)");
        }
        line.setLineCode(code);

        String name = trim(line.getLineName());
        if (name.isEmpty()) {
            throw new IllegalArgumentException("노선 이름을 입력하세요.");
        }
        line.setLineName(name);

        String shortName = trim(line.getShortName());
        line.setShortName(shortName.isEmpty() ? name : shortName);

        String badge = trim(line.getBadge());
        line.setBadge(badge.isEmpty() ? name.substring(0, 1) : badge);

        String color = trim(line.getColor());
        if (color.isEmpty()) {
            color = "#0E7490";
        }
        if (!COLOR_PATTERN.matcher(color).matches()) {
            throw new IllegalArgumentException("대표색은 #RRGGBB 형식으로 입력하세요. (예: #0E7490)");
        }
        line.setColor(color.toUpperCase());

        String colorDark = trim(line.getColorDark());
        if (!colorDark.isEmpty() && !COLOR_PATTERN.matcher(colorDark).matches()) {
            throw new IllegalArgumentException("진한 색은 #RRGGBB 형식으로 입력하세요.");
        }
        line.setColorDark(colorDark.toUpperCase());

        String anchor = trim(line.getFutureAnchor());
        line.setFutureAnchor("last".equals(anchor) ? "last" : "first");

        if (trim(line.getFutureLabel()).isEmpty()) {
            line.setFutureLabel(null);
        }
    }

    /** 노선 코드 자동 생성 (한글 이름 → 영문 슬러그). */
    public static String slugify(String raw) {
        if (raw == null) {
            return "";
        }
        // 한글 이름은 그대로 쓸 수 없으므로 line-{타임스탬프} 형태로 대체
        StringBuilder sb = new StringBuilder();
        String lower = raw.toLowerCase();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            } else if (c == ' ' || c == '_' || c == '-') {
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '-') {
                    sb.append('-');
                }
            }
        }
        String s = sb.toString();
        while (s.startsWith("-")) {
            s = s.substring(1);
        }
        while (s.endsWith("-")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.length() < 3) {
            s = "line-" + (System.currentTimeMillis() % 100000000L);
        }
        if (s.length() > 60) {
            s = s.substring(0, 60);
        }
        return s;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    // ------------------------------------------------------------------
    //  지도 편집 (관리자 · 역 단위)
    // ------------------------------------------------------------------

    /**
     * 관리자 지도용 JSON.
     *
     * <p>공개 JSON 과 같은 구조에 <b>DB 식별자</b>를 더합니다.
     * ({@code sid} = 역 ID, {@code rid} = 계통 ID) 지도에서 역을 끌거나
     * 계통 소속을 바꿀 때 이 ID 로 서버에 저장합니다.</p>
     */
    public String adminLinesJson() {
        List<MetroLine> lines = dao.findAll(true);

        StringBuilder sb = new StringBuilder(8192);
        sb.append("{\"lines\":[");

        boolean first = true;
        for (MetroLine line : lines) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            appendLine(sb, line, true);
        }

        sb.append("],\"total\":").append(lines.size());
        sb.append(",\"center\":{\"lat\":").append(DEFAULT_CENTER_LAT)
                .append(",\"lng\":").append(DEFAULT_CENTER_LNG).append("}}");
        return sb.toString();
    }

    /** 역 위치 이동. */
    public void moveStation(long stationId, double lat, double lng) {
        checkLatLng(lat, lng);
        if (stationId <= 0L) {
            throw new IllegalArgumentException("역을 지정하세요.");
        }
        MetroStation st = dao.findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        dao.moveStation(stationId, round6(lat), round6(lng));
    }

    /**
     * 한 구간(A역→B역)의 선로 조정점을 교체합니다.
     *
     * <p>지도에서 선로를 <b>도로에 맞추거나 아파트 단지를 피해가도록</b> 중간점을
     * 옮길 때 씁니다. 노선 전체를 다시 쓰지 않으므로 역 ID·계통(분기) 정의가
     * 그대로 유지됩니다.</p>
     *
     * @param lineId   노선 ID
     * @param segmentIndex 구간 시작 역의 순서 (0부터)
     * @param points   조정점 목록. 비었으면 직선으로 되돌립니다.
     * @return 저장된 조정점 개수
     */
    public int saveSegmentPoints(long lineId, int segmentIndex, List<double[]> points) {
        if (lineId <= 0L) {
            throw new IllegalArgumentException("노선을 지정하세요.");
        }

        MetroLine line = dao.findById(lineId);
        if (line == null) {
            throw new IllegalArgumentException("노선을 찾을 수 없습니다.");
        }

        List<MetroStation> sts = line.getStations();
        if (sts == null || sts.size() < 2) {
            throw new IllegalArgumentException("역이 2개 이상인 노선만 선로를 조정할 수 있습니다.");
        }
        if (segmentIndex < 0 || segmentIndex >= sts.size() - 1) {
            throw new IllegalArgumentException("구간 번호가 올바르지 않습니다. (0 ~ "
                    + (sts.size() - 2) + ")");
        }

        if (points != null && points.size() > 60) {
            throw new IllegalArgumentException("한 구간의 조정점은 60개까지 저장할 수 있습니다.");
        }

        List<MetroPathPoint> list = new ArrayList<MetroPathPoint>();
        if (points != null) {
            for (double[] xy : points) {
                if (xy == null || xy.length < 2) {
                    continue;
                }
                checkLatLng(xy[0], xy[1]);
                MetroPathPoint p = new MetroPathPoint();
                p.setLineId(lineId);
                p.setSegmentIndex(segmentIndex);
                p.setPointIndex(list.size());
                p.setLat(round6(xy[0]));
                p.setLng(round6(xy[1]));
                list.add(p);
            }
        }

        dao.replaceSegmentPathPoints(lineId, segmentIndex, list);
        return list.size();
    }

    /** 역 이름 변경. */
    public MetroStation renameStation(long stationId, String name) {
        String v = trim(name);
        if (v.isEmpty()) {
            throw new IllegalArgumentException("역 이름을 입력하세요.");
        }
        if (v.length() > 40) {
            throw new IllegalArgumentException("역 이름은 40자 이내로 입력하세요.");
        }
        MetroStation st = dao.findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        dao.renameStation(stationId, v);
        st.setStationName(v);
        st.setDisplayName(null);
        return st;
    }

    /** 역 위치 설명 변경. */
    public void setStationArea(long stationId, String area) {
        dao.updateStationArea(stationId, trim(area));
    }

    /**
     * 지도에서 찍은 좌표로 역을 새로 만듭니다.
     *
     * @param afterStationId {@code 0} 이면 맨 뒤에 붙이고, 값이 있으면 그 역 뒤에 끼워 넣습니다.
     * @return 새 역 (stationId 채워짐)
     */
    public MetroStation createStation(long lineId, long afterStationId, double lat, double lng,
                                      String name) {
        checkLatLng(lat, lng);
        MetroLine line = dao.findById(lineId);
        if (line == null) {
            throw new IllegalArgumentException("노선을 찾을 수 없습니다.");
        }

        List<MetroStation> sts = line.getStations();
        int position = sts.size();

        if (afterStationId > 0L) {
            for (int i = 0; i < sts.size(); i++) {
                if (sts.get(i).getStationId() == afterStationId) {
                    position = i + 1;
                    break;
                }
            }
        }

        String nm = trim(name);
        if (nm.isEmpty()) {
            nm = "새 역 " + (position + 1);
        }
        if (nm.length() > 40) {
            nm = nm.substring(0, 40);
        }

        MetroStation st = new MetroStation();
        st.setLineId(lineId);
        st.setStationCode(nextStationCode(line));
        st.setStationName(nm);
        st.setDisplayName(nm);
        st.setLat(round6(lat));
        st.setLng(round6(lng));
        st.setAreaDesc("");
        st.setLabelOffset((position % 2 == 0) ? "-left-16 -top-2" : "left-7 -top-2");
        st.setSortOrder(position);

        long id = dao.insertStation(lineId, position, st);
        st.setStationId(id);

        // 계통이 정의된 노선이면, 새 역을 "이웃 역이 속한 계통"에 자동으로 넣어 줍니다.
        // 그래야 분기 노선에서 역을 추가해도 선로가 끊기지 않습니다.
        try {
            List<Long> neighbourRoutes = neighbourRouteIds(sts, position);
            if (!neighbourRoutes.isEmpty()) {
                dao.setStationRoutes(id, neighbourRoutes);
            }
        } catch (RuntimeException ignore) {
            // 08 스키마 미적용 환경에서는 계통 없이 동작
        }

        return st;
    }

    /** 새 역이 들어갈 자리의 이웃 역들이 속한 계통 ID(교집합 우선). */
    private List<Long> neighbourRouteIds(List<MetroStation> stations, int position) {
        List<Long> prev = null;
        List<Long> next = null;
        try {
            if (position - 1 >= 0) {
                prev = dao.findRouteIdsOfStation(stations.get(position - 1).getStationId());
            }
            if (position < stations.size()) {
                next = dao.findRouteIdsOfStation(stations.get(position).getStationId());
            }
        } catch (RuntimeException e) {
            return new ArrayList<Long>();
        }

        List<Long> out = new ArrayList<Long>();
        if (prev != null && next != null) {
            for (Long id : prev) {
                if (next.contains(id)) {
                    out.add(id);
                }
            }
            if (!out.isEmpty()) {
                return out;
            }
        }
        if (prev != null && !prev.isEmpty()) {
            return prev;
        }
        if (next != null && !next.isEmpty()) {
            return next;
        }
        return out;
    }

    /** 이 노선에서 아직 쓰이지 않은 역 코드. (예: G01~G08 → G09) */
    public String nextStationCode(MetroLine line) {
        String prefix = "S";
        int max = 0;
        boolean any = false;

        for (MetroStation s : line.getStations()) {
            String code = trim(s.getStationCode());
            if (code.isEmpty()) {
                continue;
            }
            int i = 0;
            while (i < code.length() && !Character.isDigit(code.charAt(i))) {
                i++;
            }
            String p = code.substring(0, i);
            if (p.isEmpty()) {
                continue;
            }
            if (!any) {
                prefix = p;
                any = true;
            }
            if (p.equals(prefix) && i < code.length()) {
                try {
                    int n = Integer.parseInt(code.substring(i));
                    if (n > max) {
                        max = n;
                    }
                } catch (NumberFormatException ignore) {
                    // 숫자가 아니면 건너뜁니다.
                }
            }
        }

        int next = max + 1;
        String digits = next < 10 ? "0" + next : String.valueOf(next);
        return prefix + digits;
    }

    /** 역 삭제 (최소 2역은 유지). */
    public void deleteStation(long stationId) {
        MetroStation st = dao.findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        if (dao.countStations(st.getLineId()) <= 2L) {
            throw new IllegalArgumentException("노선에는 역이 최소 2개 필요합니다. 역을 더 추가한 뒤 삭제하세요.");
        }
        dao.deleteStation(stationId);
    }

    /** 이 역이 속한 계통 ID 목록. */
    public List<Long> stationRouteIds(long stationId) {
        try {
            return dao.findRouteIdsOfStation(stationId);
        } catch (RuntimeException e) {
            return new ArrayList<Long>();
        }
    }

    /**
     * 이 역이 어느 계통들에 속할지 지정합니다.
     *
     * <p>계통을 2개 이상 지정하면 그 역이 <b>분기(합쳐짐) 역</b>이 됩니다.</p>
     */
    public void setStationRoutes(long stationId, List<Long> routeIds) {
        if (stationId <= 0L) {
            throw new IllegalArgumentException("역을 지정하세요.");
        }
        MetroStation st = dao.findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        if (routeIds != null && !routeIds.isEmpty() && dao.countStations(st.getLineId()) < 2L) {
            throw new IllegalArgumentException("역이 2개 이상이어야 계통을 지정할 수 있습니다.");
        }
        dao.setStationRoutes(stationId, routeIds);
    }

    /**
     * 분기 계통을 하나 더 만듭니다.
     *
     * <p>계통이 하나도 없는 노선이면 먼저 전체 역을 지나는 대표 계통을 만들고,
     * 그다음 요청한 방향(앞/뒤)의 역들을 묶은 새 계통을 만듭니다.
     * 새 계통은 지정한 역을 <b>공유</b>하므로 그 역이 분기(합쳐짐) 역이 됩니다.</p>
     *
     * @param side {@code "tail"} = 이 역부터 끝까지, {@code "head"} = 처음부터 이 역까지
     * @return 만들어진 계통
     */
    public MetroRoute createBranchRoute(long lineId, long stationId, String side) {
        MetroLine line = dao.findById(lineId);
        if (line == null) {
            throw new IllegalArgumentException("노선을 찾을 수 없습니다.");
        }

        List<MetroStation> all = line.getStations();
        if (all.size() < 3) {
            throw new IllegalArgumentException("분기를 만들려면 역이 3개 이상 필요합니다.");
        }

        int at = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getStationId() == stationId) {
                at = i;
                break;
            }
        }
        if (at < 0) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }

        // 기존 계통 (없으면 전체 역으로 대표 계통을 먼저 만듭니다)
        List<MetroRoute> routes = new ArrayList<MetroRoute>(line.getRoutes());
        if (routes.isEmpty()) {
            MetroRoute base = new MetroRoute();
            base.setLineId(lineId);
            base.setRouteCode("a");
            base.setRouteName(all.get(0).getStationName() + "~" + all.get(all.size() - 1).getStationName());
            base.setBadge("");
            base.setSortOrder(0);
            base.setPrimary(true);
            base.setStations(new ArrayList<MetroStation>(all));
            routes.add(base);
        }

        // 새 계통 코드: a, b, c …
        String code = "a";
        for (int i = 1; i <= 26; i++) {
            String c = String.valueOf((char) ('a' + i - 1));
            boolean used = false;
            for (MetroRoute r : routes) {
                if (c.equalsIgnoreCase(trim(r.getRouteCode()))) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                code = c;
                break;
            }
        }

        List<MetroStation> picked = new ArrayList<MetroStation>();
        if ("head".equalsIgnoreCase(side)) {
            for (int i = 0; i <= at; i++) {
                picked.add(all.get(i));
            }
        } else {
            for (int i = at; i < all.size(); i++) {
                picked.add(all.get(i));
            }
        }
        if (picked.size() < 2) {
            throw new IllegalArgumentException("분기 계통에는 역이 2개 이상 필요합니다.");
        }

        MetroRoute branch = new MetroRoute();
        branch.setLineId(lineId);
        branch.setRouteCode(code);
        branch.setRouteName(picked.get(0).getStationName() + "~"
                + picked.get(picked.size() - 1).getStationName());
        branch.setBadge(code.toUpperCase());
        branch.setSortOrder(routes.size());
        branch.setPrimary(false);
        branch.setStations(picked);
        routes.add(branch);

        dao.replaceRoutes(lineId, routes);
        return branch;
    }

    private static void checkLatLng(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng)
                || lat < -90d || lat > 90d || lng < -180d || lng > 180d) {
            throw new IllegalArgumentException("위도(-90~90) / 경도(-180~180) 범위를 확인하세요.");
        }
    }

    private static double round6(double v) {
        return Math.round(v * 1e6) / 1e6;
    }

    // ------------------------------------------------------------------
    //  JSON 헬퍼
    // ------------------------------------------------------------------

    private static StringBuilder field(StringBuilder sb, String key, String value) {
        sb.append(quote(key)).append(':').append(quote(value));
        return sb;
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
                case '\u2028':
                    sb.append("\\u2028");
                    break;
                case '\u2029':
                    sb.append("\\u2029");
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

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return "0";
        }
        String s = String.format(java.util.Locale.US, "%.6f", v);
        // 뒤쪽 0 제거 (37.545200 → 37.5452)
        if (s.indexOf('.') >= 0) {
            int end = s.length();
            while (end > 0 && s.charAt(end - 1) == '0') {
                end--;
            }
            if (end > 0 && s.charAt(end - 1) == '.') {
                end--;
            }
            s = s.substring(0, end);
        }
        if ("-0".equals(s)) {
            return "0";
        }
        return s;
    }

    /** 폼에서 넘어온 역 목록을 화면 좌표 배열 형태로 정리합니다 (관리자 폼 표시용). */
    public static List<Map<String, Object>> stationRows(MetroLine line) {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        if (line == null) {
            return rows;
        }
        for (MetroStation s : line.getStations()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("code", s.getStationCode());
            m.put("name", s.getStationName());
            m.put("lat", s.getLatText());
            m.put("lng", s.getLngText());
            m.put("transfer", s.isTransfer());
            m.put("future", s.isFuture());
            m.put("area", s.getAreaDesc());
            m.put("transfers", s.getTransferText());
            m.put("labelOffset", s.getLabelOffset());
            rows.add(m);
        }
        return rows;
    }
}
