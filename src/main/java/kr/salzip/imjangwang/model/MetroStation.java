package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 전철역 (iw_metro_station).
 *
 * <p>한 노선에 속한 역 1개. {@code sortOrder} 가 곧 역 순서이며,
 * 앞뒤 역을 잇는 구간의 곡선 제어점은 {@link MetroPathPoint} 에 담깁니다.</p>
 */
public class MetroStation implements Serializable {

    private static final long serialVersionUID = 1L;

    private long stationId;
    private long lineId;

    private String stationCode;
    private String stationName;
    private String displayName;

    private double lat;
    private double lng;

    private boolean transfer;
    private boolean future;
    private String areaDesc;
    private String labelOffset;

    private int sortOrder;

    /** 환승 정보 (iw_metro_transfer). */
    private List<MetroTransfer> transfers = new ArrayList<MetroTransfer>();
    /** 이 역에서 다음 역으로 가는 구간의 곡선 제어점. */
    private List<MetroPathPoint> pathPoints = new ArrayList<MetroPathPoint>();

    public long getStationId() {
        return stationId;
    }

    public void setStationId(long stationId) {
        this.stationId = stationId;
    }

    public long getLineId() {
        return lineId;
    }

    public void setLineId(long lineId) {
        this.lineId = lineId;
    }

    public String getStationCode() {
        return stationCode;
    }

    public void setStationCode(String stationCode) {
        this.stationCode = stationCode;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /** 표시명이 없으면 "코드 이름" 형태로 만들어 줍니다. */
    public String getDisplayNameOrBuilt() {
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName;
        }
        return (stationCode == null ? "" : stationCode + " ") + stationName;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public boolean isTransfer() {
        return transfer;
    }

    public void setTransfer(boolean transfer) {
        this.transfer = transfer;
    }

    public boolean isFuture() {
        return future;
    }

    public void setFuture(boolean future) {
        this.future = future;
    }

    public String getAreaDesc() {
        return areaDesc;
    }

    public void setAreaDesc(String areaDesc) {
        this.areaDesc = areaDesc;
    }

    public String getLabelOffset() {
        return labelOffset;
    }

    public void setLabelOffset(String labelOffset) {
        this.labelOffset = labelOffset;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public List<MetroTransfer> getTransfers() {
        return transfers;
    }

    public void setTransfers(List<MetroTransfer> transfers) {
        this.transfers = transfers == null ? new ArrayList<MetroTransfer>() : transfers;
    }

    public List<MetroPathPoint> getPathPoints() {
        return pathPoints;
    }

    public void setPathPoints(List<MetroPathPoint> pathPoints) {
        this.pathPoints = pathPoints == null ? new ArrayList<MetroPathPoint>() : pathPoints;
    }

    /** 환승 정보를 " / " 로 이어 붙인 문자열 (관리자 목록용). */
    public String getTransferText() {
        if (transfers.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (MetroTransfer t : transfers) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(t.getTransferName());
        }
        return sb.toString();
    }

    public String getLatText() {
        return String.format("%.6f", lat);
    }

    public String getLngText() {
        return String.format("%.6f", lng);
    }
}
