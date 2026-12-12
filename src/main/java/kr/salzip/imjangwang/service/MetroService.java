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
        sb.append('{');
        field(sb, "id", line.getLineCode()).append(',');
        field(sb, "dbId", String.valueOf(line.getLineId())).append(',');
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
            appendStation(sb, line, stations.get(i), i);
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
        appendRoutes(sb, line);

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
        sb.append('{');
        field(sb, "id", "s" + idx).append(',');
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
