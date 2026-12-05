package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.AptDao;
import kr.salzip.imjangwang.model.AptComplex;
import kr.salzip.imjangwang.model.AptTrade;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 아파트 시세 비즈니스 로직.
 *
 * <p>목록/상세에 필요한 데이터를 조합하고, 차트용 수치를 가공합니다.
 * SQL 은 AptDao 에만 있고 여기서는 조합·계산만 합니다.</p>
 */
public class AptService {

    private final AptDao aptDao = new AptDao();

    /** 기본 지역 (요청 기본값: 인천광역시 검단구). */
    public static final String DEFAULT_SIGUNGU = "검단구";

    /** 차트 조회 기간 (개월). */
    public static final int CHART_MONTHS = 24;

    /**
     * 시세 목록 화면 데이터.
     *
     * @param sigungu 시군구 (null/빈값이면 전체)
     * @return complexes(최신 거래순), regions, sigungu, totals
     */
    public Map<String, Object> listData(String sigungu) {
        String raw = (sigungu == null || sigungu.trim().isEmpty()) ? null : sigungu.trim();
        // 기본 진입 화면은 항상 검단구. "ALL" 을 넘기면 전체 지역.
        boolean allRegion = "ALL".equalsIgnoreCase(raw) || "*".equals(raw);
        String region = allRegion ? null : (raw == null ? DEFAULT_SIGUNGU : raw);

        List<AptComplex> complexes = aptDao.findComplexesWithLatestTrade(region, 0);
        List<Map<String, Object>> regions = aptDao.findRegions();

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("complexes", complexes);
        data.put("regions", regions);
        data.put("sigungu", allRegion ? "전체 지역" : region);
        data.put("isAllRegion", allRegion);
        data.put("totalCount", complexes.size());

        // 목록 상단 요약 (최근 거래 기준 최고가 / 평균가)
        int maxPrice = 0;
        long sum = 0;
        int counted = 0;
        for (AptComplex c : complexes) {
            if (c.isHasLatest()) {
                maxPrice = Math.max(maxPrice, c.getLatestPrice());
                sum += c.getLatestPrice();
                counted++;
            }
        }
        int avgPrice = counted > 0 ? (int) Math.round((double) sum / counted) : 0;
        data.put("maxPrice", maxPrice);
        data.put("avgPrice", avgPrice);
        data.put("dealtCount", counted);
        // 화면 표기용 (JSP 에서 계산하지 않도록 서비스에서 문자열로 변환)
        data.put("maxPriceText", AptTrade.moneyText(maxPrice));
        data.put("avgPriceText", AptTrade.moneyText(avgPrice));
        data.put("countText", String.format("%,d", complexes.size()));
        return data;
    }

    /**
     * 아파트 상세 분석 데이터.
     *
     * @return 없으면 null
     */
    public Map<String, Object> detailData(long complexId) {
        AptComplex complex = aptDao.findComplexById(complexId);
        if (complex == null) {
            return null;
        }

        List<AptTrade> tradeList = aptDao.findTrades(complexId, AptTrade.TYPE_TRADE, 60);
        List<AptTrade> jeonseList = aptDao.findTrades(complexId, AptTrade.TYPE_JEONSE, 30);

        List<Map<String, Object>> monthly = aptDao.monthlyStats(complexId, CHART_MONTHS);
        Map<String, Object> trade12 = aptDao.tradeSummary(complexId, 12);
        Map<String, Object> jeonse12 = aptDao.jeonseSummary(complexId, 12);
        List<Map<String, Object>> areaRows = aptDao.areaBreakdown(complexId);

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("complex", complex);
        data.put("trades", tradeList);
        data.put("jeonses", jeonseList);

        // ---- 최근 거래 요약 ----
        AptTrade latest = tradeList.isEmpty() ? null : tradeList.get(0);
        data.put("latest", latest);
        data.put("hasLatest", latest != null);

        // ---- 전월 대비 / 3개월 전 대비 ----
        data.put("changeMonth", changeRate(tradeList, 1));
        data.put("changeYear", changeRate(tradeList, 12));

        // ---- 전세가율 (최근 매매 대비 최근 전세) ----
        AptTrade latestJeonse = jeonseList.isEmpty() ? null : jeonseList.get(0);
        data.put("latestJeonse", latestJeonse);
        double ratio = 0d;
        if (latest != null && latestJeonse != null && latest.getPrice() > 0) {
            ratio = (latestJeonse.getPrice() * 100.0d) / latest.getPrice();
        }
        data.put("jeonseRatio", ratio);

        // ---- 12개월 통계 ----
        data.put("trade12", trade12);
        data.put("jeonse12", jeonse12);
        long tradeTotal = aptDao.countTrades(complexId, AptTrade.TYPE_TRADE);
        long jeonseTotal = aptDao.countTrades(complexId, AptTrade.TYPE_JEONSE);
        data.put("tradeTotal", tradeTotal);
        data.put("jeonseTotal", jeonseTotal);

        // 화면 표기용 (JSP 는 값만 출력)
        double m1 = changeRate(tradeList, 1);
        double m12 = changeRate(tradeList, 12);
        data.put("changeMonthText", fmtSigned(m1));
        data.put("changeYearText", fmtSigned(m12));
        data.put("changeMonthUp", m1 > 0.05d);
        data.put("changeYearUp", m12 > 0.05d);
        data.put("jeonseRatioText", ratio > 0 ? String.format(java.util.Locale.US, "%.1f%%", ratio) : "-");
        data.put("trade12Text", summaryText(trade12));
        data.put("jeonse12Text", summaryText(jeonse12));
        data.put("trade12CountText", countText(trade12));
        data.put("trade12AvgText", avgText(trade12));
        data.put("trade12MinText", boundText(trade12, "min"));
        data.put("trade12MaxText", boundText(trade12, "max"));
        data.put("jeonse12CountText", countText(jeonse12));
        data.put("jeonse12AvgText", avgText(jeonse12));
        data.put("jeonse12MinText", boundText(jeonse12, "min"));
        data.put("jeonse12MaxText", boundText(jeonse12, "max"));
        data.put("tradeTotalText", String.format("%,d", tradeTotal));
        data.put("jeonseTotalText", String.format("%,d", jeonseTotal));
        data.put("areasText", areaText(areaRows));
        data.put("areaRows", areaRowsText(areaRows));

        // ---- 차트 데이터 (JSON 문자열로 JSP 에 넘겨 JS 가 그립니다) ----
        data.put("chartJson", buildChartJson(monthly));

        // ---- 평형별 요약 ----
        data.put("areas", areaRows);

        // ---- 분석 문장 (데이터 기반 자동 코멘트) ----
        data.put("insights", buildInsights(complex, tradeList, monthly, trade12, jeonse12, ratio));

        return data;
    }

    /**
     * 최근 거래가 대비 n개월 전 거래가의 변동률(%).
     * 비교할 거래가 없으면 0.
     */
    private double changeRate(List<AptTrade> trades, int monthsBack) {
        if (trades.size() < 2) {
            return 0d;
        }
        AptTrade now = trades.get(0);
        LocalDate target = now.getDealDate() == null ? null : now.getDealDate().minusMonths(monthsBack);
        if (target == null) {
            return 0d;
        }
        AptTrade before = null;
        for (AptTrade t : trades) {
            if (t.getDealDate() != null && !t.getDealDate().isAfter(target)) {
                before = t;
                break;
            }
        }
        if (before == null || before.getPrice() <= 0) {
            return 0d;
        }
        return ((now.getPrice() - before.getPrice()) * 100.0d) / before.getPrice();
    }

    /**
     * 차트용 JSON (외부 라이브러리 없이 직접 조립).
     * {"labels":[...],"trade":[..],"jeonse":[..],"counts":[...]}
     */
    private String buildChartJson(List<Map<String, Object>> monthly) {
        StringBuilder labels = new StringBuilder();
        StringBuilder trade = new StringBuilder();
        StringBuilder jeonse = new StringBuilder();
        StringBuilder counts = new StringBuilder();

        for (int i = 0; i < monthly.size(); i++) {
            Map<String, Object> row = monthly.get(i);
            if (i > 0) {
                labels.append(',');
                trade.append(',');
                jeonse.append(',');
                counts.append(',');
            }
            labels.append('"').append(escapeJson(String.valueOf(row.get("ym")))).append('"');
            trade.append(num(row.get("avgTrade")));
            jeonse.append(num(row.get("avgJeonse")));
            counts.append(row.get("cntTrade") == null ? "0" : String.valueOf(row.get("cntTrade")));
        }

        return "{\"labels\":[" + labels + "],\"trade\":[" + trade + "],\"jeonse\":[" + jeonse
                + "],\"counts\":[" + counts + "]}";
    }

    private String num(Object v) {
        if (v == null) {
            return "null";
        }
        double d = ((Number) v).doubleValue();
        if (d <= 0) {
            return "null";
        }
        // 만원 단위 → 억 단위로 변환해 소수 2자리
        return String.format(java.util.Locale.US, "%.2f", d / 10000.0d);
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** 데이터를 근거로 한 분석 코멘트 목록. */
    private List<String> buildInsights(AptComplex c, List<AptTrade> trades,
                                       List<Map<String, Object>> monthly,
                                       Map<String, Object> trade12, Map<String, Object> jeonse12,
                                       double jeonseRatio) {
        List<String> out = new ArrayList<String>();

        if (trades.isEmpty()) {
            out.add("표본 기간 내 등록된 매매 실거래가 없어 추세를 산출하지 못했습니다.");
            return out;
        }

        AptTrade latest = trades.get(0);
        double m1 = changeRate(trades, 1);
        double m12 = changeRate(trades, 12);

        if (Math.abs(m1) < 0.3d) {
            out.add("직전 거래 대비 " + fmt(m1) + "% 수준으로 보합세입니다.");
        } else if (m1 > 0) {
            out.add("직전 거래 대비 " + fmt(m1) + "% 상승했습니다.");
        } else {
            out.add("직전 거래 대비 " + fmt(m1) + "% 하락했습니다.");
        }

        if (Math.abs(m12) >= 0.3d) {
            out.add("1년 전 거래와 비교하면 " + fmt(m12) + "% "
                    + (m12 > 0 ? "오른" : "내린") + " 가격대입니다.");
        }

        if (jeonseRatio > 0) {
            String zone;
            if (jeonseRatio >= 80) {
                zone = "갭투자 비중이 높은 구간으로 전세가 상승 시 매매가까지 자극할 수 있습니다.";
            } else if (jeonseRatio >= 70) {
                zone = "안정적인 갭 구간으로 실수요 진입이 가능한 수준입니다.";
            } else if (jeonseRatio >= 60) {
                zone = "전세가율이 낮아 매수 부담이 상대적으로 큰 구간입니다.";
            } else {
                zone = "전세가율이 매우 낮아 임차 수요보다 매매 수요 중심 단지로 볼 수 있습니다.";
            }
            out.add(String.format("최근 전세가율은 %.1f%% 입니다. %s", jeonseRatio, zone));
        }

        Object cnt = trade12.get("count");
        if (cnt instanceof Number && ((Number) cnt).longValue() > 0) {
            out.add("최근 12개월 매매 거래는 " + ((Number) cnt).longValue() + "건으로 "
                    + ((((Number) cnt).longValue() >= 20) ? "거래가 활발한 편입니다." : "거래 회전은 다소 적은 편입니다."));
        }

        if (c.getHouseholds() != null) {
            int hh = c.getHouseholds();
            if (hh >= 1000) {
                out.add("1,000세대 이상 대단지로 시세 형성과 유동성 측면에서 유리합니다.");
            } else if (hh >= 500) {
                out.add("500세대 이상 중대형 단지로 거래 표본이 비교적 꾸준합니다.");
            }
        }

        out.add("최신 표본은 " + latest.getDealText() + " 체결된 " + latest.getAreaText()
                + " · " + latest.getPriceText() + " 거래입니다.");

        return out;
    }

    private String fmt(double v) {
        return String.format(java.util.Locale.US, "%+.1f", v);
    }

    /** 부호 있는 변동률 표기 (+1.2% / -0.8%). */
    private String fmtSigned(double v) {
        if (Math.abs(v) < 0.05d) {
            return "0.0%";
        }
        return String.format(java.util.Locale.US, "%+.1f%%", v);
    }

    /** 12개월 요약 → "평균 3억 5,200만 · 12건". */
    private String summaryText(Map<String, Object> summary) {
        if (summary == null) {
            return "표본 없음";
        }
        Object cnt = summary.get("count");
        long count = (cnt instanceof Number) ? ((Number) cnt).longValue() : 0L;
        if (count <= 0) {
            return "표본 없음";
        }
        Object avg = summary.get("avg");
        int avgPrice = (avg instanceof Number) ? (int) Math.round(((Number) avg).doubleValue()) : 0;
        return "평균 " + AptTrade.moneyText(avgPrice) + " · " + String.format("%,d", count) + "건";
    }

    /** "12건" */
    private String countText(Map<String, Object> summary) {
        if (summary == null) {
            return "-";
        }
        Object cnt = summary.get("count");
        long count = (cnt instanceof Number) ? ((Number) cnt).longValue() : 0L;
        return count <= 0 ? "-" : String.format("%,d건", count);
    }

    /** "3억 5,200만" */
    private String avgText(Map<String, Object> summary) {
        if (summary == null) {
            return "-";
        }
        Object avg = summary.get("avg");
        int v = (avg instanceof Number) ? (int) Math.round(((Number) avg).doubleValue()) : 0;
        return AptTrade.moneyText(v);
    }

    /** min/max 금액 표기. */
    private String boundText(Map<String, Object> summary, String key) {
        if (summary == null) {
            return "-";
        }
        Object v = summary.get(key);
        int price = (v instanceof Number) ? ((Number) v).intValue() : 0;
        return AptTrade.moneyText(price);
    }

    /** 평형별 요약 → "59.9㎡(18.1평) 평균 3억 5,200만 / 12건" 목록. */
    private List<String> areaText(List<Map<String, Object>> rows) {
        List<String> out = new ArrayList<String>();
        if (rows == null) {
            return out;
        }
        for (Map<String, Object> r : rows) {
            Object area = r.get("area");
            if (area == null) {
                continue;
            }
            double m2 = ((Number) area).doubleValue();
            double pyeong = m2 / 3.3058d;
            Object avg = r.get("avg");
            int avgPrice = (avg instanceof Number) ? (int) Math.round(((Number) avg).doubleValue()) : 0;
            Object cnt = r.get("count");
            long count = (cnt instanceof Number) ? ((Number) cnt).longValue() : 0L;
            out.add(String.format(java.util.Locale.US, "%.1f㎡ (%.1f평)", m2, pyeong)
                    + " 평균 " + AptTrade.moneyText(avgPrice)
                    + " / " + String.format("%,d", count) + "건");
        }
        return out;
    }

    /**
     * 평형별 표의 표시 문자열. (JSP 에서 EL 산술을 하지 않도록 전부 여기서 계산)
     * {areaM2Text, pyeongText, avgText, maxText, countText, lastDateText}
     */
    private List<Map<String, Object>> areaRowsText(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        if (rows == null) {
            return out;
        }
        for (Map<String, Object> r : rows) {
            Object area = r.get("area");
            if (area == null) {
                continue;
            }
            double m2 = ((Number) area).doubleValue();
            Object avg = r.get("avg");
            int avgPrice = (avg instanceof Number) ? (int) Math.round(((Number) avg).doubleValue()) : 0;
            Object max = r.get("max");
            int maxPrice = (max instanceof Number) ? ((Number) max).intValue() : 0;
            Object cnt = r.get("count");
            long count = (cnt instanceof Number) ? ((Number) cnt).longValue() : 0L;
            Object last = r.get("lastDate");

            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("areaM2Text", String.format(java.util.Locale.US, "%.1f", m2));
            row.put("pyeongText", String.format(java.util.Locale.US, "%.1f", m2 / 3.3058d));
            row.put("avgText", AptTrade.moneyShort(avgPrice));
            row.put("maxText", AptTrade.moneyShort(maxPrice));
            row.put("countText", String.format("%,d", count));
            row.put("lastDateText", last == null ? "-" : String.valueOf(last).replace('-', '.'));
            out.add(row);
        }
        return out;
    }
}
