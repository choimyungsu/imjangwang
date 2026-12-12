package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.MetroFuturePoint;
import kr.salzip.imjangwang.model.MetroLine;
import kr.salzip.imjangwang.model.MetroPathPoint;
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
        Map<String, MetroPathPoint> tmp = new LinkedHashMap<String, MetroPathPoint>();
        for (MetroPathPoint p : Db.query(pathSql, PATH_MAPPER)) {
            tmp.put(p.getLineId() + ":" + p.getSegmentIndex(), p);
        }
        Map<String, List<MetroPathPoint>> grouped = new LinkedHashMap<String, List<MetroPathPoint>>();
        for (MetroPathPoint p : tmp.values()) {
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
    }

    /** 노선의 장래 연장 좌표. */
    public List<MetroFuturePoint> findFuturePoints(long lineId) {
        String sql = "SELECT point_id, line_id, point_index, d_lat, d_lng "
                + "FROM iw_metro_future_point WHERE line_id = ? "
                + "ORDER BY point_index ASC, point_id ASC";
        return Db.query(sql, FUTURE_MAPPER, lineId);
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
    //  트랜잭션 헬퍼
    // ------------------------------------------------------------------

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
