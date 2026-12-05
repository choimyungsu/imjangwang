package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * 아파트 실거래 1건 (iw_apt_trade).
 *
 * <p>trade_type : TRADE(매매) | JEONSE(전세) | MONTHLY(월세)</p>
 * <p>금액은 모두 <b>만원</b> 단위로 저장합니다.</p>
 */
public class AptTrade implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_TRADE = "TRADE";
    public static final String TYPE_JEONSE = "JEONSE";
    public static final String TYPE_MONTHLY = "MONTHLY";

    private long tradeId;
    private long complexId;

    private String tradeType = TYPE_TRADE;
    private LocalDate dealDate;
    private int dealYear;
    private int dealMonth;

    private int price;
    private int monthlyFee;

    private BigDecimal areaM2;
    private Integer floor;

    private boolean canceled;
    private String source;

    public long getTradeId() {
        return tradeId;
    }

    public void setTradeId(long tradeId) {
        this.tradeId = tradeId;
    }

    public long getComplexId() {
        return complexId;
    }

    public void setComplexId(long complexId) {
        this.complexId = complexId;
    }

    public String getTradeType() {
        return tradeType;
    }

    public void setTradeType(String tradeType) {
        this.tradeType = tradeType;
    }

    public LocalDate getDealDate() {
        return dealDate;
    }

    public void setDealDate(LocalDate dealDate) {
        this.dealDate = dealDate;
    }

    public int getDealYear() {
        return dealYear;
    }

    public void setDealYear(int dealYear) {
        this.dealYear = dealYear;
    }

    public int getDealMonth() {
        return dealMonth;
    }

    public void setDealMonth(int dealMonth) {
        this.dealMonth = dealMonth;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public int getMonthlyFee() {
        return monthlyFee;
    }

    public void setMonthlyFee(int monthlyFee) {
        this.monthlyFee = monthlyFee;
    }

    public BigDecimal getAreaM2() {
        return areaM2;
    }

    public void setAreaM2(BigDecimal areaM2) {
        this.areaM2 = areaM2;
    }

    public Integer getFloor() {
        return floor;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public boolean isCanceled() {
        return canceled;
    }

    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    // ---- 표시 편의 ----

    /** 만원 단위 금액 → "3억 6,200만" / "9,500만" */
    public static String moneyText(int manwon) {
        if (manwon <= 0) {
            return "-";
        }
        long eok = manwon / 10000L;
        long rest = manwon % 10000L;
        if (eok > 0 && rest > 0) {
            return String.format("%,d억 %,d만", eok, rest);
        }
        if (eok > 0) {
            return String.format("%,d억", eok);
        }
        return String.format("%,d만", rest);
    }

    /** 짧은 금액 표기 (목록 카드용) → "3.62억" */
    public static String moneyShort(int manwon) {
        if (manwon <= 0) {
            return "-";
        }
        double eok = manwon / 10000.0d;
        if (eok >= 1) {
            return String.format("%.2f억", eok);
        }
        return String.format("%,d만", manwon);
    }

    /** "2026.11.14" */
    public String getDealText() {
        return dealDate == null ? "-" : dealDate.toString().replace('-', '.');
    }

    /** "2026.11" */
    public String getDealMonthText() {
        if (dealDate == null) {
            return "-";
        }
        return String.format("%04d.%02d", dealYear, dealMonth);
    }

    /** 전용면적 → "18.1평" */
    public String getAreaText() {
        if (areaM2 == null) {
            return "-";
        }
        return String.format("%.1f평", areaM2.doubleValue() / 3.3058d);
    }

    /** "59.98㎡" */
    public String getAreaM2Text() {
        if (areaM2 == null) {
            return "-";
        }
        return areaM2.setScale(2, RoundingMode.HALF_UP).toPlainString() + "㎡";
    }

    /** 평당가 (만원). 면적이 없으면 0. */
    public int getPricePerPyeong() {
        if (areaM2 == null || areaM2.doubleValue() <= 0) {
            return 0;
        }
        double pyeong = areaM2.doubleValue() / 3.3058d;
        return (int) Math.round(price / pyeong);
    }

    public String getPriceText() {
        return moneyText(price);
    }

    /** 평당가 표기 → "1,930만" */
    public String getPricePerPyeongText() {
        return moneyText(getPricePerPyeong());
    }

    /** "매매" / "전세" / "월세" */
    public String getTypeLabel() {
        if (TYPE_JEONSE.equals(tradeType)) {
            return "전세";
        }
        if (TYPE_MONTHLY.equals(tradeType)) {
            return "월세";
        }
        return "매매";
    }
}
