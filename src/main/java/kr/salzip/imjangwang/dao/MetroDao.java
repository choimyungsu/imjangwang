package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.MetroFuturePoint;
import kr.salzip.imjangwang.model.MetroLine;
import kr.salzip.imjangwang.model.MetroPathPoint;
import kr.salzip.imjangwang.model.MetroRoute;
import kr.salzip.imjangwang.model.MetroStation;
import kr.salzip.imjangwang.model.MetroTransfer;
import kr.salzip.imjangwang.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 전철노선 접근 객체 (iw_metro_*).
 *
 * <p>기존 DAO 규칙과 동일하게 <b>SQL 은 이 클래스 안에만</b> 존재합니다.
 * JSP 는 값을 출력만 하고, Service 가 이 DAO 를 호출합니다.</p>
 */
public class MetroDao {

    private static final String LINE_COLS =
            "l.line_id, l.line_code, l.line_name, l.short_name, l.badge, l.color, l.color_dark, "
            + "l.description, l.stub_d_lat, l.stub_d_lng, l.dir_label_forward, l.dir_label_backward, "
            + "l.future_label, l.future_anchor, l.sort_order, l.is_active, l.is_deleted";

    private static final String STATION_COLS =
            "s.station_id, s.line_id, s.station_code, s.station_name, s.display_name, "
            + "s.lat, s.lng, s.is_transfer, s.is_future, s.area_desc, s.label_offset, s.sort_order";

    private static final Db.RowMapper<MetroLine> LINE_MAPPER = new Db.RowMapper<MetroLine>() {
        @Override
        public MetroLine map(ResultSet rs) throws SQLException {
            MetroLine l = new MetroLine();
            l.setLineId(rs.getLong("line_id"));
            l.setLineCode(DaoSupport.str(rs, "line_code"));
            l.setLineName(DaoSupport.str(rs, "line_name"));
            l.setShortName(DaoSupport.str(rs, "short_name"));
            l.setBadge(DaoSupport.str(rs, "badge"));
            l.setColor(DaoSupport.str(rs, "color"));
            l.setColorDark(DaoSupport.str(rs, "color_dark"));
            l.setDescription(DaoSupport.str(rs, "description"));
            l.setStubDLat(rs.getDouble("stub_d_lat"));
            l.setStubDLng(rs.getDouble("stub_d_lng"));
            l.setDirLabelForward(DaoSupport.str(rs, "dir_label_forward"));
            l.setDirLabelBackward(DaoSupport.str(rs, "dir_label_backward"));
            l.setFutureLabel(DaoSupport.str(rs, "future_label"));
            l.setFutureAnchor(DaoSupport.str(rs, "future_anchor"));
            l.setSortOrder(rs.getInt("sort_order"));
            l.setActive(rs.getInt("is_active") == 1);
            l.setDeleted(rs.getInt("is_deleted") == 1);
            return l;
        }
    };

    private static final Db.RowMapper<MetroStation> STATION_MAPPER = new Db.RowMapper<MetroStation>() {
        @Override
        public MetroStation map(ResultSet rs) throws SQLException {
            MetroStation s = new MetroStation();
            s.setStationId(rs.getLong("station_id"));
            s.setLineId(rs.getLong("line_id"));
            s.setStationCode(DaoSupport.str(rs, "station_code"));
            s.setStationName(DaoSupport.str(rs, "station_name"));
            s.setDisplayName(DaoSupport.str(rs, "display_name"));
            s.setLat(rs.getDouble("lat"));
            s.setLng(rs.getDouble("lng"));
            s.setTransfer(rs.getInt("is_transfer") == 1);
            s.setFuture(rs.getInt("is_future") == 1);
            s.setAreaDesc(DaoSupport.str(rs, "area_desc"));
            s.setLabelOffset(DaoSupport.str(rs, "label_offset"));
            s.setSortOrder(rs.getInt("sort_order"));
            return s;
        }
    };

    private static final Db.RowMapper<MetroTransfer> TRANSFER_MAPPER = new Db.RowMapper<MetroTransfer>() {
        @Override
        public MetroTransfer map(ResultSet rs) throws SQLException {
            MetroTransfer t = new MetroTransfer();
            t.setTransferId(rs.getLong("transfer_id"));
            t.setStationId(rs.getLong("station_id"));
            t.setTransferName(DaoSupport.str(rs, "transfer_name"));
            t.setTransferColor(DaoSupport.str(rs, "transfer_color"));
            t.setSortOrder(rs.getInt("sort_order"));
            return t;
        }
    };

    private static final Db.RowMapper<MetroPathPoint> PATH_MAPPER = new Db.RowMapper<MetroPathPoint>() {
        @Override
        public MetroPathPoint map(ResultSet rs) throws SQLException {
            MetroPathPoint p = new MetroPathPoint();
            p.setPointId(rs.getLong("point_id"));
            p.setLineId(rs.getLong("line_id"));
            p.setSegmentIndex(rs.getInt("segment_index"));
            p.setPointIndex(rs.getInt("point_index"));
            p.setLat(rs.getDouble("lat"));
            p.setLng(rs.getDouble("lng"));
            return p;
        }
    };

    private static final Db.RowMapper<MetroFuturePoint> FUTURE_MAPPER = new Db.RowMapper<MetroFuturePoint>() {
        @Override
        public MetroFuturePoint map(ResultSet rs) throws SQLException {
            MetroFuturePoint p = new MetroFuturePoint();
            p.setPointId(rs.getLong("point_id"));
            p.setLineId(rs.getLong("line_id"));
            p.setPointIndex(rs.getInt("point_index"));
            p.setDLat(rs.getDouble("d_lat"));
            p.setDLng(rs.getDouble("d_lng"));
            return p;
        }
    };

    private static final Db.RowMapper<MetroRoute> ROUTE_MAPPER = new Db.RowMapper<MetroRoute>() {
        @Override
        public MetroRoute map(ResultSet rs) throws SQLException {
            MetroRoute r = new MetroRoute();
            r.setRouteId(rs.getLong("route_id"));
            r.setLineId(rs.getLong("line_id"));
            r.setRouteCode(DaoSupport.str(rs, "route_code"));
            r.setRouteName(DaoSupport.str(rs, "route_name"));
            r.setBadge(DaoSupport.str(rs, "badge"));
            r.setSortOrder(rs.getInt("sort_order"));
            r.setPrimary(rs.getInt("is_primary") == 1);
            return r;
        }
    };

    // ------------------------------------------------------------------
    //  조회
    // ------------------------------------------------------------------

    /**
     * 노선 목록 (역·환승·구간제어점 포함).
     *
     * @param includeInactive true 면 비공개 노선도 포함 (관리자 화면용)
     */
    public List<MetroLine> findAll(boolean includeInactive) {
        String sql = "SELECT " + LINE_COLS + " FROM iw_metro_line l "
                + "WHERE l.is_deleted = 0 "
                + (includeInactive ? "" : "AND l.is_active = 1 ")
                + "ORDER BY l.sort_order ASC, l.line_id ASC";
        List<MetroLine> lines = Db.query(sql, LINE_MAPPER);
        attachChildren(lines);
        return lines;
    }

    public MetroLine findById(long lineId) {
        String sql = "SELECT " + LINE_COLS + " FROM iw_metro_line l "
                + "WHERE l.line_id = ? AND l.is_deleted = 0";
        MetroLine line = Db.queryOne(sql, LINE_MAPPER, lineId);
        if (line == null) {
            return null;
        }
        List<MetroLine> one = new ArrayList<MetroLine>();
        one.add(line);
        attachChildren(one);
        return line;
    }

    public MetroLine findByCode(String code) {
        String sql = "SELECT " + LINE_COLS + " FROM iw_metro_line l "
                + "WHERE l.line_code = ? AND l.is_deleted = 0";
        MetroLine line = Db.queryOne(sql, LINE_MAPPER, code);
        if (line != null) {
            List<MetroLine> one = new ArrayList<MetroLine>();
            one.add(line);
            attachChildren(one);
        }
        return line;
    }

    /** 코드 중복 검사 (자기 자신 제외). */
    public boolean existsCode(String code, long excludeLineId) {
        String sql = "SELECT COUNT(*) FROM iw_metro_line WHERE line_code = ? AND line_id <> ?";
        return Db.queryLong(sql, code, excludeLineId) > 0L;
    }

    public long countAll(boolean includeInactive) {
        String sql = "SELECT COUNT(*) FROM iw_metro_line WHERE is_deleted = 0 "
                + (includeInactive ? "" : "AND is_active = 1");
        return Db.queryLong(sql);
    }

    /** 노선과 역·환승·구간제어점을 한 번에 조립합니다. */
    private void attachChildren(List<MetroLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Map<Long, MetroLine> byId = new LinkedHashMap<Long, MetroLine>();
        StringBuilder ids = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            MetroLine l = lines.get(i);
            byId.put(l.getLineId(), l);
            if (i > 0) {
                ids.append(',');
            }
            ids.append(l.getLineId());
        }

        // 역
        String stSql = "SELECT " + STATION_COLS + " FROM iw_metro_station s "
                + "WHERE s.line_id IN (" + ids + ") "
                + "ORDER BY s.line_id ASC, s.sort_order ASC, s.station_id ASC";
        List<MetroStation> stations = Db.query(stSql, STATION_MAPPER);

        Map<Long, MetroStation> stationById = new LinkedHashMap<Long, MetroStation>();
        StringBuilder stIds = new StringBuilder();
        for (int i = 0; i < stations.size(); i++) {
            MetroStation s = stations.get(i);
            stationById.put(s.getStationId(), s);
            MetroLine owner = byId.get(s.getLineId());
            if (owner != null) {
                owner.getStations().add(s);
            }
            if (i > 0) {
                stIds.append(',');
            }
            stIds.append(s.getStationId());
        }

        if (stations.isEmpty()) {
            return;
        }

        // 환승 정보
        String trSql = "SELECT transfer_id, station_id, transfer_name, transfer_color, sort_order "
                + "FROM iw_metro_transfer WHERE station_id IN (" + stIds + ") "
                + "ORDER BY station_id ASC, sort_order ASC, transfer_id ASC";
        for (MetroTransfer t : Db.query(trSql, TRANSFER_MAPPER)) {
            MetroStation s = stationById.get(t.getStationId());
            if (s != null) {
                s.getTransfers().add(t);
            }
        }

        // 구간 곡선 제어점 — segmentIndex 번째 역에 붙입니다.
        String pathSql = "SELECT point_id, line_id, segment_index, point_index, lat, lng "
                + "FROM iw_metro_path_point WHERE line_id IN (" + ids + ") "
                + "ORDER BY line_id ASC, segment_index ASC, point_index ASC, point_id ASC";
        /* 주의: 한 구간에는 조정점이 여러 개일 수 있으므로 반드시 모두 모아야 합니다.
           (예전에는 line:segment 를 key 로 put 해서 마지막 점 1개만 남는 버그가 있었습니다.) */
        Map<String, List<MetroPathPoint>> grouped = new LinkedHashMap<String, List<MetroPathPoint>>();
        for (MetroPathPoint p : Db.query(pathSql, PATH_MAPPER)) {
            String k = p.getLineId() + ":" + p.getSegmentIndex();
            List<MetroPathPoint> list = grouped.get(k);
            if (list == null) {
                list = new ArrayList<MetroPathPoint>();
                grouped.put(k, list);
            }
            list.add(p);
        }
        for (MetroLine l : lines) {
            List<MetroStation> sts = l.getStations();
            for (int seg = 0; seg < sts.size(); seg++) {
                List<MetroPathPoint> pts = grouped.get(l.getLineId() + ":" + seg);
                if (pts != null) {
                    sts.get(seg).setPathPoints(pts);
                }
            }
        }

        // 운행 계통(분기) — 08 스키마가 없으면 조용히 건너뜁니다.
        attachRoutes(lines, stationById);
    }

    /** 노선의 장래 연장 좌표. */
    public List<MetroFuturePoint> findFuturePoints(long lineId) {
        String sql = "SELECT point_id, line_id, point_index, d_lat, d_lng "
                + "FROM iw_metro_future_point WHERE line_id = ? "
                + "ORDER BY point_index ASC, point_id ASC";
        return Db.query(sql, FUTURE_MAPPER, lineId);
    }

    /**
     * 노선의 운행 계통(분기)과 각 계통이 지나는 역 순서를 읽어 붙입니다.
     *
     * <p>08 스키마가 아직 적용되지 않은 환경에서도 화면이 죽지 않도록
     * 예외는 삼키고 빈 목록을 돌려줍니다.</p>
     */
    private void attachRoutes(List<MetroLine> lines, Map<Long, MetroStation> stationById) {
        if (lines == null || lines.isEmpty()) {
            return;
        }

        StringBuilder ids = new StringBuilder();
        Map<Long, MetroLine> byId = new LinkedHashMap<Long, MetroLine>();
        for (int i = 0; i < lines.size(); i++) {
            MetroLine l = lines.get(i);
            byId.put(l.getLineId(), l);
            if (i > 0) {
                ids.append(',');
            }
            ids.append(l.getLineId());
        }

        List<MetroRoute> routes;
        try {
            String sql = "SELECT route_id, line_id, route_code, route_name, badge, sort_order, is_primary "
                    + "FROM iw_metro_route WHERE line_id IN (" + ids + ") "
                    + "ORDER BY line_id ASC, sort_order ASC, route_id ASC";
            routes = Db.query(sql, ROUTE_MAPPER);
        } catch (RuntimeException e) {
            // 08 스키마 미적용 → 분기 없이 단일 노선으로 동작
            return;
        }
        if (routes.isEmpty()) {
            return;
        }

        Map<Long, MetroRoute> routeById = new LinkedHashMap<Long, MetroRoute>();
        StringBuilder rIds = new StringBuilder();
        for (int i = 0; i < routes.size(); i++) {
            MetroRoute r = routes.get(i);
            routeById.put(r.getRouteId(), r);
            MetroLine owner = byId.get(r.getLineId());
            if (owner != null) {
                owner.getRoutes().add(r);
            }
            if (i > 0) {
                rIds.append(',');
            }
            rIds.append(r.getRouteId());
        }

        // 계통별 역 순서
        String rsSql = "SELECT route_id, station_id FROM iw_metro_route_station "
                + "WHERE route_id IN (" + rIds + ") "
                + "ORDER BY route_id ASC, sort_order ASC, route_station_id ASC";
        for (LongPair pair : Db.query(rsSql, new Db.RowMapper<LongPair>() {
            @Override
            public LongPair map(ResultSet rs) throws SQLException {
                return new LongPair(rs.getLong("route_id"), rs.getLong("station_id"));
            }
        })) {
            MetroRoute route = routeById.get(pair.a);
            MetroStation st = stationById.get(pair.b);
            if (route != null && st != null) {
                route.getStations().add(st);
            }
        }
    }

    /** 두 개의 long 을 담는 최소 홀더 (계통-역 연결 조회용). */
    private static final class LongPair {
        private final long a;
        private final long b;

        private LongPair(long a, long b) {
            this.a = a;
            this.b = b;
        }
    }

    // ------------------------------------------------------------------
    //  저장
    // ------------------------------------------------------------------

    public long insert(final MetroLine line) {
        String sql = "INSERT INTO iw_metro_line "
                + "(line_code, line_name, short_name, badge, color, color_dark, description, "
                + " stub_d_lat, stub_d_lng, dir_label_forward, dir_label_backward, "
                + " future_label, future_anchor, sort_order, is_active) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        return Db.insert(sql,
                line.getLineCode(), line.getLineName(), line.getShortName(), line.getBadge(),
                line.getColor(), line.getColorDark(), line.getDescription(),
                line.getStubDLat(), line.getStubDLng(),
                line.getDirLabelForward(), line.getDirLabelBackward(),
                line.getFutureLabel(), line.getFutureAnchor(),
                line.getSortOrder(), line.isActive() ? 1 : 0);
    }

    public void update(final MetroLine line) {
        String sql = "UPDATE iw_metro_line SET "
                + "line_code = ?, line_name = ?, short_name = ?, badge = ?, color = ?, color_dark = ?, "
                + "description = ?, stub_d_lat = ?, stub_d_lng = ?, "
                + "dir_label_forward = ?, dir_label_backward = ?, "
                + "future_label = ?, future_anchor = ?, sort_order = ?, is_active = ?, "
                + "updated_at = NOW() "
                + "WHERE line_id = ?";
        Db.update(sql,
                line.getLineCode(), line.getLineName(), line.getShortName(), line.getBadge(),
                line.getColor(), line.getColorDark(), line.getDescription(),
                line.getStubDLat(), line.getStubDLng(),
                line.getDirLabelForward(), line.getDirLabelBackward(),
                line.getFutureLabel(), line.getFutureAnchor(),
                line.getSortOrder(), line.isActive() ? 1 : 0, line.getLineId());
    }

    /** 소프트 삭제. */
    public void softDelete(long lineId) {
        Db.update("UPDATE iw_metro_line SET is_deleted = 1, is_active = 0, updated_at = NOW() "
                + "WHERE line_id = ?", lineId);
    }

    /** 역 이하 전체를 지우고 다시 넣습니다 (한 트랜잭션). */
    public void replaceStations(final long lineId, final List<MetroStation> stations) {
        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                // 역 삭제 → 환승 정보는 FK CASCADE 로 함께 삭제
                exec(con, "DELETE FROM iw_metro_station WHERE line_id = ?", lineId);
                // 구간 제어점 삭제
                exec(con, "DELETE FROM iw_metro_path_point WHERE line_id = ?", lineId);

                if (stations == null) {
                    return;
                }

                for (int i = 0; i < stations.size(); i++) {
                    MetroStation s = stations.get(i);

                    long stationId = insertReturningKey(con,
                            "INSERT INTO iw_metro_station "
                            + "(line_id, station_code, station_name, display_name, lat, lng, "
                            + " is_transfer, is_future, area_desc, label_offset, sort_order) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                            lineId, s.getStationCode(), s.getStationName(),
                            s.getDisplayNameOrBuilt(), s.getLat(), s.getLng(),
                            s.isTransfer() ? 1 : 0, s.isFuture() ? 1 : 0,
                            nullToEmpty(s.getAreaDesc()), nullToEmpty(s.getLabelOffset()), i);
                    // 계통(iw_metro_route_station)이 이 역을 가리킬 수 있도록 ID 를 되돌려 줍니다.
                    s.setStationId(stationId);
                    s.setLineId(lineId);

                    List<MetroTransfer> transfers = s.getTransfers();
                    for (int j = 0; j < transfers.size(); j++) {
                        MetroTransfer t = transfers.get(j);
                        if (t.getTransferName() == null || t.getTransferName().trim().isEmpty()) {
                            continue;
                        }
                        exec(con, "INSERT INTO iw_metro_transfer "
                                + "(station_id, transfer_name, transfer_color, sort_order) "
                                + "VALUES (?,?,?,?)",
                                stationId, t.getTransferName().trim(),
                                nullToEmpty(t.getTransferColor()), j);
                    }

                    List<MetroPathPoint> pts = s.getPathPoints();
                    for (int k = 0; k < pts.size(); k++) {
                        MetroPathPoint p = pts.get(k);
                        exec(con, "INSERT INTO iw_metro_path_point "
                                + "(line_id, segment_index, point_index, lat, lng) "
                                + "VALUES (?,?,?,?,?)",
                                lineId, i, k, p.getLat(), p.getLng());
                    }
                }
            }
        });
    }

    /**
     * 운행 계통(분기)을 교체합니다.
     *
     * <p>{@code routes} 가 {@code null} 이면 계통 테이블을 건드리지 않습니다.
     * 빈 목록이면 모든 계통을 지워 단일 직선 노선으로 되돌립니다.</p>
     *
     * <p>계통의 역은 {@code station.getStationId()} 로 연결합니다.
     * 따라서 {@link #replaceStations} 를 <b>먼저</b> 호출해 역 ID 를 확정한 뒤
     * 이 메서드를 호출해야 합니다.</p>
     */
    public void replaceRoutes(final long lineId, final List<MetroRoute> routes) {
        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "DELETE FROM iw_metro_route WHERE line_id = ?", lineId);
                if (routes == null || routes.isEmpty()) {
                    return;
                }

                for (int i = 0; i < routes.size(); i++) {
                    MetroRoute r = routes.get(i);

                    String code = r.getRouteCode();
                    if (code == null || code.trim().isEmpty()) {
                        code = "r" + (i + 1);
                    }
                    String name = r.getRouteName();
                    if (name == null || name.trim().isEmpty()) {
                        name = code;
                    }

                    long routeId = insertReturningKey(con,
                            "INSERT INTO iw_metro_route "
                            + "(line_id, route_code, route_name, badge, sort_order, is_primary) "
                            + "VALUES (?,?,?,?,?,?)",
                            lineId, code.trim(), name.trim(),
                            nullToEmpty(r.getBadge()), i,
                            (r.isPrimary() || (i == 0 && !hasPrimary(routes))) ? 1 : 0);

                    List<MetroStation> sts = r.getStations();
                    for (int j = 0; j < sts.size(); j++) {
                        MetroStation s = sts.get(j);
                        if (s.getStationId() <= 0L) {
                            continue;
                        }
                        exec(con, "INSERT INTO iw_metro_route_station "
                                + "(route_id, station_id, sort_order) VALUES (?,?,?)",
                                routeId, s.getStationId(), j);
                    }
                }
            }
        });
    }

    /** 대표 계통이 하나라도 지정되어 있는지. */
    private static boolean hasPrimary(List<MetroRoute> routes) {
        for (int i = 0; i < routes.size(); i++) {
            if (routes.get(i).isPrimary()) {
                return true;
            }
        }
        return false;
    }

    /** 장래 연장 좌표를 교체합니다. */
    public void replaceFuturePoints(final long lineId, final List<MetroFuturePoint> points) {
        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "DELETE FROM iw_metro_future_point WHERE line_id = ?", lineId);
                if (points == null) {
                    return;
                }
                for (int i = 0; i < points.size(); i++) {
                    MetroFuturePoint p = points.get(i);
                    exec(con, "INSERT INTO iw_metro_future_point "
                            + "(line_id, point_index, d_lat, d_lng) VALUES (?,?,?,?)",
                            lineId, i, p.getDLat(), p.getDLng());
                }
            }
        });
    }

    // ------------------------------------------------------------------
    //  지도 편집용 (역 1개 단위)
    //
    //  지도에서 역을 끌거나 이름을 바꾸면 노선 전체를 다시 쓰지 않고
    //  그 역 한 줄만 고칩니다. 역 ID 가 유지되므로 계통(분기) 정의도
    //  그대로 살아 있습니다.
    // ------------------------------------------------------------------

    /** 역 1개 조회. */
    public MetroStation findStation(long stationId) {
        String sql = "SELECT " + STATION_COLS + " FROM iw_metro_station s WHERE s.station_id = ?";
        return Db.queryOne(sql, STATION_MAPPER, stationId);
    }

    /** 역 위치만 이동. */
    public void moveStation(long stationId, double lat, double lng) {
        Db.update("UPDATE iw_metro_station SET lat = ?, lng = ? WHERE station_id = ?",
                lat, lng, stationId);
    }

    /** 역 이름만 변경 (표시명은 비워 두어 \"코드 이름\" 으로 다시 만들어지게 합니다). */
    public void renameStation(long stationId, String name) {
        Db.update("UPDATE iw_metro_station SET station_name = ?, display_name = NULL WHERE station_id = ?",
                name, stationId);
    }

    /** 역 위치 설명 변경. */
    public void updateStationArea(long stationId, String area) {
        Db.update("UPDATE iw_metro_station SET area_desc = ? WHERE station_id = ?", area, stationId);
    }

    /**
     * 한 구간(A역→B역)의 선로 조정점(제어점)만 교체합니다.
     *
     * <p>노선 전체를 다시 쓰지 않으므로 역 ID·계통(분기) 정의가 그대로 유지됩니다.
     * 지도에서 선로를 도로에 맞추거나 건물을 피해갈 때 씁니다.</p>
     *
     * @param lineId       노선 ID
     * @param segmentIndex 구간 시작 역의 순서(0부터)
     * @param points       조정점 목록 (비었거나 null 이면 직선으로 되돌립니다)
     */
    public void replaceSegmentPathPoints(final long lineId, final int segmentIndex,
                                         final List<MetroPathPoint> points) {
        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "DELETE FROM iw_metro_path_point WHERE line_id = ? AND segment_index = ?",
                        lineId, segmentIndex);

                if (points == null || points.isEmpty()) {
                    return;
                }

                for (int k = 0; k < points.size(); k++) {
                    MetroPathPoint p = points.get(k);
                    exec(con, "INSERT INTO iw_metro_path_point "
                                    + "(line_id, segment_index, point_index, lat, lng) VALUES (?,?,?,?,?)",
                            lineId, segmentIndex, k, p.getLat(), p.getLng());
                }
            }
        });
    }

    /**
     * 역을 지정한 순서(position)에 새로 넣습니다.
     *
     * <p>뒤쪽 역의 sort_order 와 구간 제어점(segment_index)을 한 칸씩 밀고,
     * 새 역이 끼어든 구간의 곡선은 지웁니다(직선으로 다시 그려집니다).</p>
     *
     * @param position 0부터 시작하는 역 순서
     * @return 새 역 ID
     */
    public long insertStation(final long lineId, final int position, MetroStation st) {
        final int p = Math.max(0, position);
        final long[] holder = new long[1];

        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "UPDATE iw_metro_station SET sort_order = sort_order + 1 "
                        + "WHERE line_id = ? AND sort_order >= ?", lineId, p);
                exec(con, "UPDATE iw_metro_path_point SET segment_index = segment_index + 1 "
                        + "WHERE line_id = ? AND segment_index >= ?", lineId, p);
                if (p >= 1) {
                    // 기존 구간(p-1)의 곡선은 새 역이 끼어들면서 의미가 없어집니다.
                    exec(con, "DELETE FROM iw_metro_path_point WHERE line_id = ? AND segment_index = ?",
                            lineId, p - 1);
                }

                holder[0] = insertReturningKey(con,
                        "INSERT INTO iw_metro_station "
                        + "(line_id, station_code, station_name, display_name, lat, lng, "
                        + " is_transfer, is_future, area_desc, label_offset, sort_order) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        lineId, st.getStationCode(), st.getStationName(), st.getStationName(),
                        st.getLat(), st.getLng(), st.isTransfer() ? 1 : 0, 0,
                        nullToEmpty(st.getAreaDesc()), nullToEmpty(st.getLabelOffset()), p);
            }
        });

        return holder[0];
    }

    /**
     * 역 1개를 삭제하고 뒤쪽 순서를 당깁니다.
     * 환승 정보·계통 소속은 FK CASCADE 로 함께 지워집니다.
     */
    public void deleteStation(final long stationId) {
        final MetroStation st = findStation(stationId);
        if (st == null) {
            return;
        }
        final long lineId = st.getLineId();
        final int p = Math.max(0, st.getSortOrder());

        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "DELETE FROM iw_metro_station WHERE station_id = ?", stationId);

                exec(con, "UPDATE iw_metro_station SET sort_order = sort_order - 1 "
                        + "WHERE line_id = ? AND sort_order > ?", lineId, p);

                // 삭제된 역으로 들어오던 구간(p-1)과 나가던 구간(p)의 곡선을 지웁니다.
                exec(con, "DELETE FROM iw_metro_path_point WHERE line_id = ? AND segment_index = ?",
                        lineId, p);
                if (p >= 1) {
                    exec(con, "DELETE FROM iw_metro_path_point WHERE line_id = ? AND segment_index = ?",
                            lineId, p - 1);
                }
                exec(con, "UPDATE iw_metro_path_point SET segment_index = segment_index - 1 "
                        + "WHERE line_id = ? AND segment_index > ?", lineId, p);
            }
        });
    }

    /** 한 역이 속한 계통 ID 목록. */
    public List<Long> findRouteIdsOfStation(long stationId) {
        return Db.query("SELECT route_id FROM iw_metro_route_station WHERE station_id = ?",
                new Db.RowMapper<Long>() {
                    @Override
                    public Long map(ResultSet rs) throws SQLException {
                        return Long.valueOf(rs.getLong(1));
                    }
                }, stationId);
    }

    /**
     * 한 역이 어느 운행 계통들에 속하는지를 통째로 바꿉니다.
     *
     * <p>여러 계통에 속하면 그 역이 <b>분기(합쳐짐) 역</b>이 됩니다.
     * 계통 안에서의 순서는 노선의 역 순서(sort_order)를 그대로 따릅니다.</p>
     *
     * @param routeIds 이 역이 속해야 하는 계통 ID 목록 (없으면 전부 해제)
     */
    public void setStationRoutes(final long stationId, final List<Long> routeIds) {
        final MetroStation st = findStation(stationId);
        if (st == null) {
            throw new IllegalArgumentException("역을 찾을 수 없습니다.");
        }
        final long lineId = st.getLineId();

        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                List<Long> keep = new ArrayList<Long>();
                if (routeIds != null) {
                    for (Long id : routeIds) {
                        if (id != null && id.longValue() > 0L && !keep.contains(id)) {
                            keep.add(id);
                        }
                    }
                }

                List<Long> current = new ArrayList<Long>();
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT route_id FROM iw_metro_route_station WHERE station_id = ?")) {
                    ps.setLong(1, stationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            current.add(Long.valueOf(rs.getLong(1)));
                        }
                    }
                }

                // 해제
                for (Long id : current) {
                    if (!keep.contains(id)) {
                        exec(con, "DELETE FROM iw_metro_route_station WHERE route_id = ? AND station_id = ?",
                                id, stationId);
                        renumberRoute(con, id.longValue());
                    }
                }

                // 추가 — 노선 역 순서를 기준으로 끼워 넣습니다.
                for (Long id : keep) {
                    if (current.contains(id)) {
                        continue;
                    }
                    if (!routeBelongsToLine(con, id.longValue(), lineId)) {
                        continue;
                    }
                    long pos = queryLongInTx(con,
                            "SELECT COUNT(*) FROM iw_metro_route_station rs "
                            + "JOIN iw_metro_station s ON s.station_id = rs.station_id "
                            + "WHERE rs.route_id = ? AND s.sort_order < ?",
                            id, st.getSortOrder());
                    exec(con, "UPDATE iw_metro_route_station SET sort_order = sort_order + 1 "
                            + "WHERE route_id = ? AND sort_order >= ?", id, pos);
                    exec(con, "INSERT INTO iw_metro_route_station (route_id, station_id, sort_order) "
                            + "VALUES (?,?,?)", id, stationId, pos);
                    renumberRoute(con, id.longValue());
                }
            }
        });
    }

    /** 계통 안의 역 순서를 0부터 다시 매깁니다. */
    private static void renumberRoute(Connection con, long routeId) throws SQLException {
        List<Long> ids = new ArrayList<Long>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT station_id FROM iw_metro_route_station WHERE route_id = ? "
                + "ORDER BY sort_order ASC, route_station_id ASC")) {
            ps.setLong(1, routeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(Long.valueOf(rs.getLong(1)));
                }
            }
        }
        for (int i = 0; i < ids.size(); i++) {
            exec(con, "UPDATE iw_metro_route_station SET sort_order = ? "
                    + "WHERE route_id = ? AND station_id = ?", i, routeId, ids.get(i));
        }
    }

    /** 계통이 그 노선 소속인지. */
    private static boolean routeBelongsToLine(Connection con, long routeId, long lineId)
            throws SQLException {
        return queryLongInTx(con,
                "SELECT COUNT(*) FROM iw_metro_route WHERE route_id = ? AND line_id = ?",
                routeId, lineId) > 0L;
    }

    /** 계통에 속한 역 수. */
    public long countRouteStations(long routeId) {
        return Db.queryLong("SELECT COUNT(*) FROM iw_metro_route_station WHERE route_id = ?", routeId);
    }

    /** 노선의 역 수. */
    public long countStations(long lineId) {
        return Db.queryLong("SELECT COUNT(*) FROM iw_metro_station WHERE line_id = ?", lineId);
    }

    // ------------------------------------------------------------------
    //  트랜잭션 헬퍼
    // ------------------------------------------------------------------

    private static long queryLongInTx(Connection con, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static void exec(Connection con, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    private static long insertReturningKey(Connection con, String sql, Object... params)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
