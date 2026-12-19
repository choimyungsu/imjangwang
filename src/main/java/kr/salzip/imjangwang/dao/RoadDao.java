package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Road;
import kr.salzip.imjangwang.model.RoadPhoto;
import kr.salzip.imjangwang.model.RoadPoint;
import kr.salzip.imjangwang.model.RoadSite;
import kr.salzip.imjangwang.util.Db;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 도로(공사 노선) 접근 객체.
 *
 * <p>테이블 4개를 다룹니다.</p>
 * <ul>
 *   <li>{@code iw_road} — 도로 1개 (도로명·공사기간·접속도로)</li>
 *   <li>{@code iw_road_point} — 지도 선형 좌표</li>
 *   <li>{@code iw_road_site} — 사진 매핑 지점</li>
 *   <li>{@code iw_road_photo} — 지점별 사진 (기간대별 여러 장)</li>
 * </ul>
 *
 * <p>모든 SQL 은 이 클래스 안에서 PreparedStatement 로만 실행합니다.</p>
 */
public class RoadDao {

    private static final String ROAD_COLS =
            "r.road_id, r.road_code, r.road_name, r.short_name, r.color, r.color_dark, "
            + "r.description, r.work_start, r.work_end, r.work_period, r.connect_road, "
            + "r.contractor, r.sort_order, r.is_active, r.is_deleted, r.created_at, r.updated_at";

    /** 목록용 — 개수 집계를 함께 가져옵니다. */
    private static final String ROAD_LIST_COLS = ROAD_COLS
            + ", (SELECT COUNT(*) FROM iw_road_point p WHERE p.road_id = r.road_id) AS point_count"
            + ", (SELECT COUNT(*) FROM iw_road_site s WHERE s.road_id = r.road_id) AS site_count"
            + ", (SELECT COUNT(*) FROM iw_road_photo ph WHERE ph.road_id = r.road_id) AS photo_count";

    private static final Db.RowMapper<Road> ROAD_MAPPER = new Db.RowMapper<Road>() {
        @Override
        public Road map(ResultSet rs) throws SQLException {
            Road r = new Road();
            r.setRoadId(rs.getLong("road_id"));
            r.setRoadCode(rs.getString("road_code"));
            r.setRoadName(rs.getString("road_name"));
            r.setShortName(rs.getString("short_name"));
            r.setColor(rs.getString("color"));
            r.setColorDark(rs.getString("color_dark"));
            r.setDescription(rs.getString("description"));
            r.setWorkStart(localDate(rs, "work_start"));
            r.setWorkEnd(localDate(rs, "work_end"));
            r.setWorkPeriod(rs.getString("work_period"));
            r.setConnectRoad(rs.getString("connect_road"));
            r.setContractor(rs.getString("contractor"));
            r.setSortOrder(rs.getInt("sort_order"));
            r.setActive(rs.getInt("is_active") == 1);
            r.setDeleted(rs.getInt("is_deleted") == 1);
            r.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            r.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            return r;
        }
    };

    /** 목록용 매퍼 — 개수 집계까지 읽습니다. */
    private static final Db.RowMapper<Road> ROAD_LIST_MAPPER = new Db.RowMapper<Road>() {
        @Override
        public Road map(ResultSet rs) throws SQLException {
            Road r = ROAD_MAPPER.map(rs);
            // 개수만 알면 되므로 빈 자리표시자 점/지점/사진을 채워 넣습니다.
            r.setPoints(countStub(rs.getInt("point_count")));
            r.setSites(countStubSite(rs.getInt("site_count")));
            r.setPhotos(countStubPhoto(rs.getInt("photo_count")));
            return r;
        }
    };

    private static final Db.RowMapper<RoadPoint> POINT_MAPPER = new Db.RowMapper<RoadPoint>() {
        @Override
        public RoadPoint map(ResultSet rs) throws SQLException {
            RoadPoint p = new RoadPoint();
            p.setPointId(rs.getLong("point_id"));
            p.setRoadId(rs.getLong("road_id"));
            p.setPointIndex(rs.getInt("point_index"));
            p.setLat(rs.getDouble("lat"));
            p.setLng(rs.getDouble("lng"));
            return p;
        }
    };

    private static final Db.RowMapper<RoadSite> SITE_MAPPER = new Db.RowMapper<RoadSite>() {
        @Override
        public RoadSite map(ResultSet rs) throws SQLException {
            RoadSite s = new RoadSite();
            s.setSiteId(rs.getLong("site_id"));
            s.setRoadId(rs.getLong("road_id"));
            s.setSiteCode(rs.getString("site_code"));
            s.setSiteName(rs.getString("site_name"));
            s.setLat(rs.getDouble("lat"));
            s.setLng(rs.getDouble("lng"));
            s.setAddress(rs.getString("address"));
            s.setConnectRoad(rs.getString("connect_road"));
            s.setSortOrder(rs.getInt("sort_order"));
            s.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return s;
        }
    };

    private static final Db.RowMapper<RoadPhoto> PHOTO_MAPPER = new Db.RowMapper<RoadPhoto>() {
        @Override
        public RoadPhoto map(ResultSet rs) throws SQLException {
            RoadPhoto p = new RoadPhoto();
            p.setPhotoId(rs.getLong("photo_id"));
            p.setRoadId(rs.getLong("road_id"));
            p.setSiteId(rs.getLong("site_id"));
            p.setPeriodLabel(rs.getString("period_label"));
            p.setTakenAt(localDate(rs, "taken_at"));
            p.setCaption(rs.getString("caption"));
            p.setFilePath(rs.getString("file_path"));
            p.setOriginalName(rs.getString("original_name"));
            p.setMimeType(rs.getString("mime_type"));
            p.setFileSize(rs.getLong("file_size"));
            p.setSortOrder(rs.getInt("sort_order"));
            p.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return p;
        }
    };

    // ------------------------------------------------------------------
    //  조회
    // ------------------------------------------------------------------

    /**
     * 목록 (개수 집계 포함).
     *
     * @param activeOnly true 면 공개 도로만
     */
    public List<Road> findAll(boolean activeOnly) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(ROAD_LIST_COLS)
           .append(" FROM iw_road r WHERE r.is_deleted = 0");
        if (activeOnly) {
            sql.append(" AND r.is_active = 1");
        }
        sql.append(" ORDER BY r.sort_order ASC, r.road_id ASC");
        return Db.query(sql.toString(), ROAD_LIST_MAPPER);
    }

    /**
     * 상세 1건 — 선형 좌표·지점·사진까지 모두 채웁니다.
     *
     * @param roadId 도로 ID
     * @param activeOnly true 면 비공개 도로는 null
     */
    public Road findById(long roadId, boolean activeOnly) {
        if (roadId <= 0L) {
            return null;
        }
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(ROAD_COLS)
           .append(" FROM iw_road r WHERE r.road_id = ? AND r.is_deleted = 0");
        if (activeOnly) {
            sql.append(" AND r.is_active = 1");
        }
        Road road = Db.queryOne(sql.toString(), ROAD_MAPPER, roadId);
        if (road == null) {
            return null;
        }
        attachDetail(road);
        return road;
    }

    /** 코드로 상세 조회. */
    public Road findByCode(String code, boolean activeOnly) {
        if (code == null || code.trim().isEmpty()) {
            return null;
        }
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(ROAD_COLS)
           .append(" FROM iw_road r WHERE r.road_code = ? AND r.is_deleted = 0");
        if (activeOnly) {
            sql.append(" AND r.is_active = 1");
        }
        Road road = Db.queryOne(sql.toString(), ROAD_MAPPER, code.trim());
        if (road == null) {
            return null;
        }
        attachDetail(road);
        return road;
    }

    /** 상세 조립 — 좌표·지점·사진을 한 번에 읽어 붙입니다. */
    private void attachDetail(Road road) {
        long roadId = road.getRoadId();
        road.setPoints(findPoints(roadId));

        List<RoadSite> sites = findSites(roadId);
        List<RoadPhoto> photos = findPhotos(roadId);

        // 사이트별로 사진 묶기
        Map<Long, List<RoadPhoto>> bySite = new LinkedHashMap<Long, List<RoadPhoto>>();
        for (RoadSite s : sites) {
            bySite.put(s.getSiteId(), new ArrayList<RoadPhoto>());
        }
        for (RoadPhoto p : photos) {
            List<RoadPhoto> list = bySite.get(p.getSiteId());
            if (list != null) {
                list.add(p);
            }
        }
        for (RoadSite s : sites) {
            s.setPhotos(bySite.get(s.getSiteId()));
        }

        road.setSites(sites);
        road.setPhotos(photos);
    }

    /** 선형 좌표 (point_index 순). */
    public List<RoadPoint> findPoints(long roadId) {
        String sql = "SELECT point_id, road_id, point_index, lat, lng FROM iw_road_point "
                + "WHERE road_id = ? ORDER BY point_index ASC, point_id ASC";
        return Db.query(sql, POINT_MAPPER, roadId);
    }

    /** 사진 매핑 지점 (sort_order 순). */
    public List<RoadSite> findSites(long roadId) {
        String sql = "SELECT site_id, road_id, site_code, site_name, lat, lng, address, "
                + "connect_road, sort_order, created_at FROM iw_road_site "
                + "WHERE road_id = ? ORDER BY sort_order ASC, site_id ASC";
        return Db.query(sql, SITE_MAPPER, roadId);
    }

    /**
     * 도로에 속하지 않는 "독립 지점" (road_id IS NULL).
     *
     * <p>도로와 연관이 없어도 지점을 찍고 사진을 올릴 수 있습니다.</p>
     */
    public List<RoadSite> findStandaloneSites() {
        String sql = "SELECT site_id, road_id, site_code, site_name, lat, lng, address, "
                + "connect_road, sort_order, created_at FROM iw_road_site "
                + "WHERE road_id IS NULL ORDER BY sort_order ASC, site_id ASC";
        return Db.query(sql, SITE_MAPPER);
    }

    /** 지점 1건. */
    public RoadSite findSite(long siteId) {
        String sql = "SELECT site_id, road_id, site_code, site_name, lat, lng, address, "
                + "connect_road, sort_order, created_at FROM iw_road_site WHERE site_id = ?";
        return Db.queryOne(sql, SITE_MAPPER, siteId);
    }

    /** 도로의 전체 사진 (기간대 → 지점 → 정렬 순). */
    public List<RoadPhoto> findPhotos(long roadId) {
        String sql = "SELECT photo_id, road_id, site_id, period_label, taken_at, caption, "
                + "file_path, original_name, mime_type, file_size, sort_order, created_at "
                + "FROM iw_road_photo WHERE road_id = ? "
                + "ORDER BY period_label ASC, site_id ASC, sort_order ASC, photo_id ASC";
        return Db.query(sql, PHOTO_MAPPER, roadId);
    }

    /** 지점 1곳의 사진. */
    public List<RoadPhoto> findPhotosBySite(long siteId) {
        String sql = "SELECT photo_id, road_id, site_id, period_label, taken_at, caption, "
                + "file_path, original_name, mime_type, file_size, sort_order, created_at "
                + "FROM iw_road_photo WHERE site_id = ? "
                + "ORDER BY period_label ASC, sort_order ASC, photo_id ASC";
        return Db.query(sql, PHOTO_MAPPER, siteId);
    }

    /** 사진 1장. */
    public RoadPhoto findPhoto(long photoId) {
        String sql = "SELECT photo_id, road_id, site_id, period_label, taken_at, caption, "
                + "file_path, original_name, mime_type, file_size, sort_order, created_at "
                + "FROM iw_road_photo WHERE photo_id = ?";
        return Db.queryOne(sql, PHOTO_MAPPER, photoId);
    }

    /** 전체 도로 수 (정렬 기본값 계산용). */
    public int countAll() {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_road WHERE is_deleted = 0");
    }

    /** 코드 중복 검사. */
    public boolean isCodeTaken(String code, long excludeId) {
        if (code == null || code.trim().isEmpty()) {
            return false;
        }
        long n = Db.queryLong(
                "SELECT COUNT(*) FROM iw_road WHERE road_code = ? AND is_deleted = 0 AND road_id <> ?",
                code.trim(), excludeId);
        return n > 0L;
    }

    /** 같은 코드로 소프트 삭제된 행이 있으면 되살릴 때 씁니다. */
    public long findDeletedIdByCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return 0L;
        }
        return Db.queryLong(
                "SELECT road_id FROM iw_road WHERE road_code = ? AND is_deleted = 1 "
                + "ORDER BY road_id DESC LIMIT 1", code.trim());
    }

    /** 최대 정렬 순서. */
    public int maxSortOrder() {
        return (int) Db.queryLong("SELECT COALESCE(MAX(sort_order), 0) FROM iw_road WHERE is_deleted = 0");
    }

    // ------------------------------------------------------------------
    //  저장 (도로 메타)
    // ------------------------------------------------------------------

    /**
     * 도로 메타를 저장합니다 (신규/수정).
     *
     * <p>선형·지점·사진은 건드리지 않습니다. 선형은
     * {@link #replacePoints(long, List)}, 지점은 개별 메서드로 다룹니다.</p>
     *
     * @return 저장된 road_id
     */
    public long save(Road r) {
        if (r.getRoadId() > 0L) {
            String sql = "UPDATE iw_road SET road_code = ?, road_name = ?, short_name = ?, "
                    + "color = ?, color_dark = ?, description = ?, work_start = ?, work_end = ?, "
                    + "work_period = ?, connect_road = ?, contractor = ?, sort_order = ?, "
                    + "is_active = ?, is_deleted = 0, updated_at = NOW() WHERE road_id = ?";
            Db.update(sql,
                    r.getRoadCode(), r.getRoadName(), r.getShortName(),
                    r.getColor(), emptyToNull(r.getColorDark()), emptyToNull(r.getDescription()),
                    toSqlDate(r.getWorkStart()), toSqlDate(r.getWorkEnd()),
                    emptyToNull(r.getWorkPeriod()), emptyToNull(r.getConnectRoad()),
                    emptyToNull(r.getContractor()), r.getSortOrder(),
                    r.isActive() ? 1 : 0, r.getRoadId());
            return r.getRoadId();
        }

        String sql = "INSERT INTO iw_road (road_code, road_name, short_name, color, color_dark, "
                + "description, work_start, work_end, work_period, connect_road, contractor, "
                + "sort_order, is_active, is_deleted) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,0)";
        return Db.insert(sql,
                r.getRoadCode(), r.getRoadName(), r.getShortName(),
                r.getColor(), emptyToNull(r.getColorDark()), emptyToNull(r.getDescription()),
                toSqlDate(r.getWorkStart()), toSqlDate(r.getWorkEnd()),
                emptyToNull(r.getWorkPeriod()), emptyToNull(r.getConnectRoad()),
                emptyToNull(r.getContractor()), r.getSortOrder(),
                r.isActive() ? 1 : 0);
    }

    /** 소프트 삭제. */
    public void softDelete(long roadId) {
        Db.update("UPDATE iw_road SET is_deleted = 1, updated_at = NOW() WHERE road_id = ?", roadId);
    }

    // ------------------------------------------------------------------
    //  선형 좌표
    // ------------------------------------------------------------------

    /**
     * 선형 좌표를 통째로 교체합니다.
     *
     * <p>지도에서 도로를 다시 그리면 이 메서드 하나로 반영됩니다.
     * 지점(site)·사진은 건드리지 않습니다.</p>
     */
    public void replacePoints(final long roadId, final List<RoadPoint> points) {
        Db.inTransaction(new Db.TxWork() {
            @Override
            public void run(Connection con) throws SQLException {
                exec(con, "DELETE FROM iw_road_point WHERE road_id = ?", roadId);
                if (points == null || points.isEmpty()) {
                    return;
                }
                int idx = 0;
                for (RoadPoint p : points) {
                    exec(con, "INSERT INTO iw_road_point (road_id, point_index, lat, lng) VALUES (?,?,?,?)",
                            roadId, idx++, p.getLat(), p.getLng());
                }
            }
        });
    }

    // ------------------------------------------------------------------
    //  사진 매핑 지점
    // ------------------------------------------------------------------

    /** 지점 추가. roadId 가 0 이면 도로에 속하지 않는 독립 지점(road_id NULL)으로 저장합니다. */
    public long insertSite(RoadSite s) {
        String sql = "INSERT INTO iw_road_site (road_id, site_code, site_name, lat, lng, address, "
                + "connect_road, sort_order) VALUES (?,?,?,?,?,?,?,?)";
        Object roadId = s.getRoadId() > 0L ? Long.valueOf(s.getRoadId()) : null;
        return Db.insert(sql, roadId, s.getSiteCode(), s.getSiteName(), s.getLat(), s.getLng(),
                emptyToNull(s.getAddress()), emptyToNull(s.getConnectRoad()), s.getSortOrder());
    }

    /** 지점 수정 (이름·위치·설명). */
    public void updateSite(RoadSite s) {
        String sql = "UPDATE iw_road_site SET site_name = ?, lat = ?, lng = ?, address = ?, "
                + "connect_road = ? WHERE site_id = ?";
        Db.update(sql, s.getSiteName(), s.getLat(), s.getLng(),
                emptyToNull(s.getAddress()), emptyToNull(s.getConnectRoad()), s.getSiteId());
    }

    /** 지점 삭제 — 사진도 CASCADE 로 함께 삭제됩니다. */
    public void deleteSite(long siteId) {
        Db.update("DELETE FROM iw_road_site WHERE site_id = ?", siteId);
    }

    /** roadId 가 0 이면 독립 지점(road_id IS NULL) 을 대상으로 합니다. */
    private static String roadScope(long roadId) {
        return roadId > 0L ? "road_id = ?" : "road_id IS NULL";
    }

    private static Object roadScopeParam(long roadId) {
        return roadId > 0L ? Long.valueOf(roadId) : null;
    }

    /** 다음 지점 코드 (P01, P02 …). roadId 0 이면 독립 지점 전용 번호를 씁니다. */
    public String nextSiteCode(long roadId) {
        String scope = roadScope(roadId);
        Object param = roadScopeParam(roadId);
        int n = (int) (roadId > 0L
                ? Db.queryLong("SELECT COUNT(*) FROM iw_road_site WHERE " + scope, param)
                : Db.queryLong("SELECT COUNT(*) FROM iw_road_site WHERE " + scope));
        // 삭제 후 번호가 겹치지 않도록 최대 번호를 기준으로 씁니다.
        String codeSql = "SELECT site_code FROM iw_road_site WHERE " + scope;
        List<String> codes = roadId > 0L
                ? Db.query(codeSql, new Db.RowMapper<String>() {
                    @Override
                    public String map(ResultSet rs) throws SQLException {
                        return rs.getString("site_code");
                    }
                }, param)
                : Db.query(codeSql, new Db.RowMapper<String>() {
                    @Override
                    public String map(ResultSet rs) throws SQLException {
                        return rs.getString("site_code");
                    }
                });
        int max = 0;
        for (String c : codes) {
            if (c != null && c.length() > 1 && c.charAt(0) == 'P') {
                try {
                    max = Math.max(max, Integer.parseInt(c.substring(1)));
                } catch (NumberFormatException ignore) {
                    // 무시
                }
            }
        }
        int next = Math.max(max, n) + 1;
        return String.format("P%02d", next);
    }

    /** 다음 지점 정렬 순서. */
    public int nextSiteSort(long roadId) {
        String scope = roadScope(roadId);
        String sql = "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM iw_road_site WHERE " + scope;
        return (int) (roadId > 0L
                ? Db.queryLong(sql, roadScopeParam(roadId))
                : Db.queryLong(sql));
    }

    /** 도로의 지점 개수. */
    public int countSites(long roadId) {
        String scope = roadScope(roadId);
        return (int) (roadId > 0L
                ? Db.queryLong("SELECT COUNT(*) FROM iw_road_site WHERE " + scope, roadScopeParam(roadId))
                : Db.queryLong("SELECT COUNT(*) FROM iw_road_site WHERE " + scope));
    }

    /** 독립 지점 수. */
    public int countStandaloneSites() {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_road_site WHERE road_id IS NULL");
    }

    // ------------------------------------------------------------------
    //  사진
    // ------------------------------------------------------------------

    /** 사진 등록. roadId 가 0 이면 독립 지점 사진(road_id NULL)으로 저장합니다. */
    public long insertPhoto(RoadPhoto p) {
        String sql = "INSERT INTO iw_road_photo (road_id, site_id, period_label, taken_at, caption, "
                + "file_path, original_name, mime_type, file_size, sort_order) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?)";
        Object roadId = p.getRoadId() > 0L ? Long.valueOf(p.getRoadId()) : null;
        return Db.insert(sql, roadId, p.getSiteId(), p.getPeriodLabel(),
                toSqlDate(p.getTakenAt()), emptyToNull(p.getCaption()),
                p.getFilePath(), p.getOriginalName(), p.getMimeType(), p.getFileSize(),
                p.getSortOrder());
    }

    /** 사진 설명·기간대 수정. */
    public void updatePhoto(RoadPhoto p) {
        Db.update("UPDATE iw_road_photo SET period_label = ?, taken_at = ?, caption = ? WHERE photo_id = ?",
                p.getPeriodLabel(), toSqlDate(p.getTakenAt()), emptyToNull(p.getCaption()),
                p.getPhotoId());
    }

    /** 사진 삭제 (DB 행만 — 실제 파일은 서비스가 지웁니다). */
    public void deletePhoto(long photoId) {
        Db.update("DELETE FROM iw_road_photo WHERE photo_id = ?", photoId);
    }

    /** 다음 사진 정렬 순서. */
    public int nextPhotoSort(long siteId) {
        return (int) Db.queryLong(
                "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM iw_road_photo WHERE site_id = ?", siteId);
    }

    /** 도로의 사진 총 장수. */
    public int countPhotos(long roadId) {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_road_photo WHERE road_id = ?", roadId);
    }

    /** 한 지점의 사진 장수. */
    public int countPhotosBySite(long siteId) {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_road_photo WHERE site_id = ?", siteId);
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------

    private static void exec(Connection con, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    /** ResultSet 의 DATE 컬럼 → LocalDate (null 안전). */
    private static LocalDate localDate(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    /** LocalDate → java.sql.Date (null 안전). */
    private static Date toSqlDate(LocalDate d) {
        return d == null ? null : Date.valueOf(d);
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    // ---- 목록용 개수 자리표시자 (선형/지점/사진을 실제로 읽지 않고 개수만) ----

    private static List<RoadPoint> countStub(int n) {
        List<RoadPoint> list = new ArrayList<RoadPoint>();
        for (int i = 0; i < n; i++) {
            list.add(new RoadPoint());
        }
        return list;
    }

    private static List<RoadSite> countStubSite(int n) {
        List<RoadSite> list = new ArrayList<RoadSite>();
        for (int i = 0; i < n; i++) {
            RoadSite s = new RoadSite();
            // 개수만 필요하므로 이름을 비워 둡니다.
            list.add(s);
        }
        return list;
    }

    private static List<RoadPhoto> countStubPhoto(int n) {
        List<RoadPhoto> list = new ArrayList<RoadPhoto>();
        for (int i = 0; i < n; i++) {
            list.add(new RoadPhoto());
        }
        return list;
    }
}
