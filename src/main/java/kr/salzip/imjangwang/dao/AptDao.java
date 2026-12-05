package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.AptComplex;
import kr.salzip.imjangwang.model.AptTrade;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 아파트 시세 접근 객체 (iw_apt_complex / iw_apt_trade).
 *
 * <p>기존 DAO 규칙과 동일하게 <b>SQL 은 이 클래스 안에만</b> 존재합니다.
 * JSP 는 값만 출력하고, Service 가 이 DAO 를 호출합니다.</p>
 */
public class AptDao {

    private static final String COMPLEX_COLS =
            "x.complex_id, x.complex_name, x.complex_slug, x.region_sido, x.region_sigungu, "
            + "x.dong, x.address, x.built_year, x.households, x.building_count, x.max_floor, "
            + "x.builder, x.is_active, x.is_deleted";

    private static final String TRADE_COLS =
            "t.trade_id, t.complex_id, t.trade_type, t.deal_date, t.deal_year, t.deal_month, "
            + "t.price, t.monthly_fee, t.area_m2, t.floor, t.is_canceled, t.source";

    /** 공개 노출 조건. */
    private static final String ACTIVE_COND = "x.is_active = 1 AND x.is_deleted = 0";

    private final Db.RowMapper<AptComplex> COMPLEX_MAPPER = new Db.RowMapper<AptComplex>() {
        @Override
        public AptComplex map(ResultSet rs) throws SQLException {
            AptComplex c = new AptComplex();
            c.setComplexId(rs.getLong("complex_id"));
            c.setComplexName(rs.getString("complex_name"));
            c.setComplexSlug(rs.getString("complex_slug"));
            c.setRegionSido(rs.getString("region_sido"));
            c.setRegionSigungu(rs.getString("region_sigungu"));
            c.setDong(rs.getString("dong"));
            c.setAddress(rs.getString("address"));
            c.setBuiltYear(nullableInt(rs, "built_year"));
            c.setHouseholds(nullableInt(rs, "households"));
            c.setBuildingCount(nullableInt(rs, "building_count"));
            c.setMaxFloor(nullableInt(rs, "max_floor"));
            c.setBuilder(rs.getString("builder"));
            c.setActive(rs.getInt("is_active") == 1);
            c.setDeleted(rs.getInt("is_deleted") == 1);
            return c;
        }
    };

    private final Db.RowMapper<AptTrade> TRADE_MAPPER = new Db.RowMapper<AptTrade>() {
        @Override
        public AptTrade map(ResultSet rs) throws SQLException {
            AptTrade t = new AptTrade();
            t.setTradeId(rs.getLong("trade_id"));
            t.setComplexId(rs.getLong("complex_id"));
            t.setTradeType(rs.getString("trade_type"));
            java.sql.Date d = rs.getDate("deal_date");
            t.setDealDate(d == null ? null : d.toLocalDate());
            t.setDealYear(rs.getInt("deal_year"));
            t.setDealMonth(rs.getInt("deal_month"));
            t.setPrice(rs.getInt("price"));
            t.setMonthlyFee(rs.getInt("monthly_fee"));
            t.setAreaM2(rs.getBigDecimal("area_m2"));
            t.setFloor(nullableInt(rs, "floor"));
            t.setCanceled(rs.getInt("is_canceled") == 1);
            t.setSource(rs.getString("source"));
            return t;
        }
    };

    private static Integer nullableInt(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    // ==================================================================
    //  단지
    // ==================================================================

    /** 노출 중인 단지 전체 (이름순). */
    public List<AptComplex> findActiveComplexes() {
        String sql = "SELECT " + COMPLEX_COLS + " FROM iw_apt_complex x "
                + "WHERE " + ACTIVE_COND + " ORDER BY x.dong ASC, x.complex_name ASC";
        return Db.query(sql, COMPLEX_MAPPER);
    }

    public AptComplex findComplexById(long complexId) {
        String sql = "SELECT " + COMPLEX_COLS + " FROM iw_apt_complex x "
                + "WHERE x.complex_id = ? AND " + ACTIVE_COND;
        return Db.queryOne(sql, COMPLEX_MAPPER, complexId);
    }

    public AptComplex findComplexBySlug(String slug) {
        String sql = "SELECT " + COMPLEX_COLS + " FROM iw_apt_complex x "
                + "WHERE x.complex_slug = ? AND " + ACTIVE_COND;
        return Db.queryOne(sql, COMPLEX_MAPPER, slug);
    }

    /** 지역(시군구) 목록 + 단지 수. */
    public List<Map<String, Object>> findRegions() {
        String sql = "SELECT x.region_sigungu AS sigungu, COUNT(*) AS cnt "
                + "FROM iw_apt_complex x WHERE " + ACTIVE_COND
                + " GROUP BY x.region_sigungu ORDER BY cnt DESC, sigungu ASC";
        return Db.query(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("sigungu", rs.getString("sigungu"));
                m.put("count", rs.getLong("cnt"));
                return m;
            }
        });
    }

    /**
     * 단지별 최근 매매 1건을 붙여서 목록을 만듭니다.
     * (단지 테이블과 상관 서브쿼리로 조인해 정렬은 최신 거래일 DESC)
     */
    public List<AptComplex> findComplexesWithLatestTrade(String sigungu, int limit) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(COMPLEX_COLS).append(", ")
           .append("lt.price AS lt_price, lt.deal_date AS lt_date, lt.area_m2 AS lt_area ")
           .append("FROM iw_apt_complex x ")
           .append("LEFT JOIN ( ")
           .append("  SELECT t1.complex_id, t1.price, t1.deal_date, t1.area_m2 ")
           .append("  FROM iw_apt_trade t1 ")
           .append("  INNER JOIN ( ")
           .append("    SELECT complex_id, MAX(deal_date) AS md FROM iw_apt_trade ")
           .append("    WHERE trade_type = 'TRADE' AND is_canceled = 0 GROUP BY complex_id ")
           .append("  ) t2 ON t2.complex_id = t1.complex_id AND t2.md = t1.deal_date ")
           .append("  WHERE t1.trade_type = 'TRADE' AND t1.is_canceled = 0 ")
           .append("  GROUP BY t1.complex_id ")
           .append(") lt ON lt.complex_id = x.complex_id ")
           .append("WHERE ").append(ACTIVE_COND);

        java.util.List<Object> params = new java.util.ArrayList<Object>();
        if (sigungu != null && !sigungu.trim().isEmpty()) {
            sql.append(" AND x.region_sigungu = ?");
            params.add(sigungu.trim());
        }
        sql.append(" ORDER BY (lt.deal_date IS NULL) ASC, lt.deal_date DESC, x.complex_name ASC");
        if (limit > 0) {
            sql.append(" LIMIT ?");
            params.add(limit);
        }

        return Db.query(sql.toString(), new Db.RowMapper<AptComplex>() {
            @Override
            public AptComplex map(ResultSet rs) throws SQLException {
                AptComplex c = COMPLEX_MAPPER.map(rs);
                long lid = rs.getLong("complex_id");
                if (lid > 0) {
                    int price = rs.getInt("lt_price");
                    if (!rs.wasNull()) {
                        c.setHasLatest(true);
                        c.setLatestPrice(price);
                        java.sql.Date d = rs.getDate("lt_date");
                        c.setLatestDealDate(d == null ? null : d.toLocalDate());
                        c.setLatestAreaM2(rs.getBigDecimal("lt_area"));
                    }
                }
                return c;
            }
        }, params.toArray());
    }

    // ==================================================================
    //  거래
    // ==================================================================

    /** 단지의 매매 실거래 (최신순). */
    public List<AptTrade> findTrades(long complexId, String tradeType, int limit) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(TRADE_COLS).append(" FROM iw_apt_trade t ")
           .append("WHERE t.complex_id = ? AND t.trade_type = ? AND t.is_canceled = 0 ")
           .append("ORDER BY t.deal_date DESC, t.trade_id DESC");
        if (limit > 0) {
            sql.append(" LIMIT ?");
            return Db.query(sql.toString(), TRADE_MAPPER, complexId, tradeType, limit);
        }
        return Db.query(sql.toString(), TRADE_MAPPER, complexId, tradeType);
    }

    /**
     * 월별 집계 (차트용). 매매/전세 각각 월평균가·건수를 돌려줍니다.
     * 반환: [{ym, avgTrade, cntTrade, avgJeonse, cntJeonse}, ...] 오래된 달 → 최신 달
     */
    public List<Map<String, Object>> monthlyStats(long complexId, int months) {
        String sql =
                "SELECT CONCAT(t.deal_year, '-', LPAD(t.deal_month, 2, '0')) AS ym, "
              + "       t.trade_type, "
              + "       AVG(t.price) AS avg_price, "
              + "       COUNT(*) AS cnt "
              + "FROM iw_apt_trade t "
              + "WHERE t.complex_id = ? AND t.is_canceled = 0 AND t.trade_type IN ('TRADE','JEONSE') "
              + "  AND t.deal_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) "
              + "GROUP BY ym, t.trade_type "
              + "ORDER BY ym ASC";
        List<Map<String, Object>> rows = Db.query(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("ym", rs.getString("ym"));
                m.put("type", rs.getString("trade_type"));
                m.put("avg", rs.getDouble("avg_price"));
                m.put("count", rs.getLong("cnt"));
                return m;
            }
        }, complexId, months);

        // ym 기준으로 매매/전세를 한 행으로 합칩니다.
        Map<String, Map<String, Object>> merged = new LinkedHashMap<String, Map<String, Object>>();
        for (Map<String, Object> r : rows) {
            String ym = (String) r.get("ym");
            Map<String, Object> row = merged.get(ym);
            if (row == null) {
                row = new LinkedHashMap<String, Object>();
                row.put("ym", ym);
                row.put("avgTrade", 0d);
                row.put("cntTrade", 0L);
                row.put("avgJeonse", 0d);
                row.put("cntJeonse", 0L);
                merged.put(ym, row);
            }
            if ("TRADE".equals(r.get("type"))) {
                row.put("avgTrade", r.get("avg"));
                row.put("cntTrade", r.get("count"));
            } else {
                row.put("avgJeonse", r.get("avg"));
                row.put("cntJeonse", r.get("count"));
            }
        }
        return new java.util.ArrayList<Map<String, Object>>(merged.values());
    }

    /** 단지 통계 요약 (최근 N개월 매매 기준). */
    public Map<String, Object> tradeSummary(long complexId, int months) {
        String sql =
                "SELECT COUNT(*) AS cnt, "
              + "       AVG(t.price) AS avg_price, "
              + "       MIN(t.price) AS min_price, "
              + "       MAX(t.price) AS max_price "
              + "FROM iw_apt_trade t "
              + "WHERE t.complex_id = ? AND t.trade_type = 'TRADE' AND t.is_canceled = 0 "
              + "  AND t.deal_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH)";
        Map<String, Object> m = Db.queryOne(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> r = new LinkedHashMap<String, Object>();
                r.put("count", rs.getLong("cnt"));
                r.put("avg", rs.getDouble("avg_price"));
                r.put("min", rs.getInt("min_price"));
                r.put("max", rs.getInt("max_price"));
                return r;
            }
        }, complexId, months);
        return m == null ? new LinkedHashMap<String, Object>() : m;
    }

    /** 단지 통계 요약 (전세). */
    public Map<String, Object> jeonseSummary(long complexId, int months) {
        String sql =
                "SELECT COUNT(*) AS cnt, "
              + "       AVG(t.price) AS avg_price, "
              + "       MIN(t.price) AS min_price, "
              + "       MAX(t.price) AS max_price "
              + "FROM iw_apt_trade t "
              + "WHERE t.complex_id = ? AND t.trade_type = 'JEONSE' AND t.is_canceled = 0 "
              + "  AND t.deal_date >= DATE_SUB(CURDATE(), INTERVAL ? MONTH)";
        Map<String, Object> m = Db.queryOne(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> r = new LinkedHashMap<String, Object>();
                r.put("count", rs.getLong("cnt"));
                r.put("avg", rs.getDouble("avg_price"));
                r.put("min", rs.getInt("min_price"));
                r.put("max", rs.getInt("max_price"));
                return r;
            }
        }, complexId, months);
        return m == null ? new LinkedHashMap<String, Object>() : m;
    }

    /** 평형(전용면적)별 최근 매매 요약 — 분석 화면의 타입별 표. */
    public List<Map<String, Object>> areaBreakdown(long complexId) {
        String sql =
                "SELECT t.area_m2 AS area, COUNT(*) AS cnt, "
              + "       AVG(t.price) AS avg_price, MAX(t.price) AS max_price, "
              + "       MAX(t.deal_date) AS last_date "
              + "FROM iw_apt_trade t "
              + "WHERE t.complex_id = ? AND t.trade_type = 'TRADE' AND t.is_canceled = 0 "
              + "GROUP BY t.area_m2 ORDER BY t.area_m2 ASC";
        return Db.query(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> r = new LinkedHashMap<String, Object>();
                r.put("area", rs.getBigDecimal("area"));
                r.put("count", rs.getLong("cnt"));
                r.put("avg", rs.getDouble("avg_price"));
                r.put("max", rs.getInt("max_price"));
                java.sql.Date d = rs.getDate("last_date");
                r.put("lastDate", d == null ? null : d.toLocalDate());
                return r;
            }
        }, complexId);
    }

    /** 전체 거래 건수 (통계 표기용). */
    public long countTrades(long complexId, String tradeType) {
        return Db.queryLong("SELECT COUNT(*) FROM iw_apt_trade "
                + "WHERE complex_id = ? AND trade_type = ? AND is_canceled = 0", complexId, tradeType);
    }
}
