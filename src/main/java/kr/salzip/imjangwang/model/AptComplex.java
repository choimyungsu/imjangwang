package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 아파트 단지 (iw_apt_complex).
 *
 * <p>시세 메뉴는 기존 콘텐츠(iw_content)와 분리된 영역이라
 * Content 모델을 건드리지 않고 별도 모델을 사용합니다.</p>
 */
public class AptComplex implements Serializable {

    private static final long serialVersionUID = 1L;

    private long complexId;
    private String complexName;
    private String complexSlug;

    private String regionSido;
    private String regionSigungu;
    private String dong;
    private String address;

    private Integer builtYear;
    private Integer households;
    private Integer buildingCount;
    private Integer maxFloor;
    private String builder;

    private boolean active;
    private boolean deleted;

    // ---- 목록/상세 표시용 (DAO·Service 가 채웁니다) ----
    private boolean hasLatest;
    private int latestPrice;
    private LocalDate latestDealDate;
    private java.math.BigDecimal latestAreaM2;

    public long getComplexId() {
        return complexId;
    }

    public void setComplexId(long complexId) {
        this.complexId = complexId;
    }

    public String getComplexName() {
        return complexName;
    }

    public void setComplexName(String complexName) {
        this.complexName = complexName;
    }

    public String getComplexSlug() {
        return complexSlug;
    }

    public void setComplexSlug(String complexSlug) {
        this.complexSlug = complexSlug;
    }

    public String getRegionSido() {
        return regionSido;
    }

    public void setRegionSido(String regionSido) {
        this.regionSido = regionSido;
    }

    public String getRegionSigungu() {
        return regionSigungu;
    }

    public void setRegionSigungu(String regionSigungu) {
        this.regionSigungu = regionSigungu;
    }

    public String getDong() {
        return dong;
    }

    public void setDong(String dong) {
        this.dong = dong;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Integer getBuiltYear() {
        return builtYear;
    }

    public void setBuiltYear(Integer builtYear) {
        this.builtYear = builtYear;
    }

    public Integer getHouseholds() {
        return households;
    }

    public void setHouseholds(Integer households) {
        this.households = households;
    }

    public Integer getBuildingCount() {
        return buildingCount;
    }

    public void setBuildingCount(Integer buildingCount) {
        this.buildingCount = buildingCount;
    }

    public Integer getMaxFloor() {
        return maxFloor;
    }

    public void setMaxFloor(Integer maxFloor) {
        this.maxFloor = maxFloor;
    }

    public String getBuilder() {
        return builder;
    }

    public void setBuilder(String builder) {
        this.builder = builder;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public boolean isHasLatest() {
        return hasLatest;
    }

    public void setHasLatest(boolean hasLatest) {
        this.hasLatest = hasLatest;
    }

    public int getLatestPrice() {
        return latestPrice;
    }

    public void setLatestPrice(int latestPrice) {
        this.latestPrice = latestPrice;
    }

    public LocalDate getLatestDealDate() {
        return latestDealDate;
    }

    public void setLatestDealDate(LocalDate latestDealDate) {
        this.latestDealDate = latestDealDate;
    }

    public java.math.BigDecimal getLatestAreaM2() {
        return latestAreaM2;
    }

    public void setLatestAreaM2(java.math.BigDecimal latestAreaM2) {
        this.latestAreaM2 = latestAreaM2;
    }

    // ---- 표시 편의 ----

    /** "검단구 아라동" */
    public String getRegionText() {
        StringBuilder sb = new StringBuilder();
        if (regionSigungu != null) {
            sb.append(regionSigungu);
        }
        if (dong != null && !dong.isEmpty()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(dong);
        }
        return sb.toString();
    }

    /** "2020년 · 1,208세대" */
    public String getSpecText() {
        StringBuilder sb = new StringBuilder();
        if (builtYear != null) {
            sb.append(builtYear).append("년");
        }
        if (households != null) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(String.format("%,d", households)).append("세대");
        }
        if (maxFloor != null) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append("최고 ").append(maxFloor).append("층");
        }
        return sb.toString();
    }

    /** 최근 매매가 (만원 → "3억 6,200만") */
    public String getLatestPriceText() {
        return hasLatest ? AptTrade.moneyText(latestPrice) : "-";
    }

    /** 최근 거래일 (yyyy.MM.dd) */
    public String getLatestDealText() {
        if (latestDealDate == null) {
            return "-";
        }
        return latestDealDate.toString().replace('-', '.');
    }

    /** 최근 거래 평형 (예: 18.1평) */
    public String getLatestAreaText() {
        if (latestAreaM2 == null) {
            return "-";
        }
        double pyeong = latestAreaM2.doubleValue() / 3.3058d;
        return String.format("%.1f평", pyeong);
    }
}
