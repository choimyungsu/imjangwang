package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 전철 노선 (iw_metro_line).
 *
 * <p>전철노선보기(/network) 화면 전용 모델입니다. 기존 Content 모델과
 * 완전히 분리되어 있어 다른 화면에는 영향을 주지 않습니다.</p>
 */
public class MetroLine implements Serializable {

    private static final long serialVersionUID = 1L;

    private long lineId;

    private String lineCode;
    private String lineName;
    private String shortName;
    private String badge;
    private String color;
    private String colorDark;

    private String description;

    private double stubDLat;
    private double stubDLng;

    private String dirLabelForward;
    private String dirLabelBackward;

    private String futureLabel;
    private String futureAnchor;

    private int sortOrder;
    private boolean active;
    private boolean deleted;

    // ---- 조립용 (DAO 가 채웁니다) ----
    private List<MetroStation> stations = new ArrayList<MetroStation>();

    public long getLineId() {
        return lineId;
    }

    public void setLineId(long lineId) {
        this.lineId = lineId;
    }

    public String getLineCode() {
        return lineCode;
    }

    public void setLineCode(String lineCode) {
        this.lineCode = lineCode;
    }

    public String getLineName() {
        return lineName;
    }

    public void setLineName(String lineName) {
        this.lineName = lineName;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    /** 진한 색이 비어 있으면 대표색을 그대로 사용합니다. */
    public String getColorDark() {
        return (colorDark == null || colorDark.trim().isEmpty()) ? color : colorDark;
    }

    public void setColorDark(String colorDark) {
        this.colorDark = colorDark;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getStubDLat() {
        return stubDLat;
    }

    public void setStubDLat(double stubDLat) {
        this.stubDLat = stubDLat;
    }

    public double getStubDLng() {
        return stubDLng;
    }

    public void setStubDLng(double stubDLng) {
        this.stubDLng = stubDLng;
    }

    public String getDirLabelForward() {
        return dirLabelForward;
    }

    public void setDirLabelForward(String dirLabelForward) {
        this.dirLabelForward = dirLabelForward;
    }

    public String getDirLabelBackward() {
        return dirLabelBackward;
    }

    public void setDirLabelBackward(String dirLabelBackward) {
        this.dirLabelBackward = dirLabelBackward;
    }

    public String getFutureLabel() {
        return futureLabel;
    }

    public void setFutureLabel(String futureLabel) {
        this.futureLabel = futureLabel;
    }

    public String getFutureAnchor() {
        return futureAnchor;
    }

    public void setFutureAnchor(String futureAnchor) {
        this.futureAnchor = futureAnchor;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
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

    public List<MetroStation> getStations() {
        return stations;
    }

    public void setStations(List<MetroStation> stations) {
        this.stations = stations == null ? new ArrayList<MetroStation>() : stations;
    }

    public int getStationCount() {
        return stations.size();
    }

    /** 기점 역 이름. */
    public String getFirstStationName() {
        return stations.isEmpty() ? "" : stations.get(0).getStationName();
    }

    /** 종점 역 이름. */
    public String getLastStationName() {
        return stations.isEmpty() ? "" : stations.get(stations.size() - 1).getStationName();
    }

    /** 방향 표기가 없으면 기점/종점 이름으로 만들어 줍니다. */
    public String getForwardLabelOrDefault() {
        if (dirLabelForward != null && !dirLabelForward.trim().isEmpty()) {
            return dirLabelForward;
        }
        return getLastStationName() + "행";
    }

    public String getBackwardLabelOrDefault() {
        if (dirLabelBackward != null && !dirLabelBackward.trim().isEmpty()) {
            return dirLabelBackward;
        }
        return getFirstStationName() + "행";
    }

    /** 목록/탭 표시용 짧은 이름 (없으면 정식 명칭). */
    public String getShortNameOrName() {
        return (shortName == null || shortName.trim().isEmpty()) ? lineName : shortName;
    }

    /** 배지 글자 (없으면 이름 첫 글자). */
    public String getBadgeOrFirst() {
        if (badge != null && !badge.trim().isEmpty()) {
            return badge;
        }
        String n = getShortNameOrName();
        return n == null || n.isEmpty() ? "노" : n.substring(0, 1);
    }

    public boolean isHasFuture() {
        return futureLabel != null && !futureLabel.trim().isEmpty();
    }

    public String getActiveText() {
        return active ? "공개" : "비공개";
    }

    public String getStationCountText() {
        return String.format("%,d", stations.size());
    }
}
