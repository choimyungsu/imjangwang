package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 도로 (iw_road).
 *
 * <p>지역 개발 정보 중 <b>도로 공사 노선</b>을 지도에 그리고 관리합니다.
 * 전철노선(MetroLine)과 같은 컨셉이지만, 역 대신 <b>선형 좌표</b>와
 * <b>지정 위치(사진 매핑 지점)</b>를 가집니다.</p>
 */
public class Road implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DOT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private long roadId;

    private String roadCode;
    private String roadName;
    private String shortName;

    private String color;
    private String colorDark;

    private String description;

    private LocalDate workStart;
    private LocalDate workEnd;
    private String workPeriod;

    private String connectRoad;
    private String contractor;

    private int sortOrder;
    private boolean active;
    private boolean deleted;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 조립용 (DAO 가 채웁니다) ----
    /** 도로 선형 좌표 (point_index 순서). */
    private List<RoadPoint> points = new ArrayList<RoadPoint>();
    /** 사진 매핑 지점. */
    private List<RoadSite> sites = new ArrayList<RoadSite>();
    /** 전체 사진 (사이트별로도 묶여 있습니다). */
    private List<RoadPhoto> photos = new ArrayList<RoadPhoto>();

    public long getRoadId() {
        return roadId;
    }

    public void setRoadId(long roadId) {
        this.roadId = roadId;
    }

    public String getRoadCode() {
        return roadCode;
    }

    public void setRoadCode(String roadCode) {
        this.roadCode = roadCode;
    }

    public String getRoadName() {
        return roadName;
    }

    public void setRoadName(String roadName) {
        this.roadName = roadName;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    /** 짧은 이름이 없으면 도로명을 씁니다. */
    public String getShortNameOrName() {
        return (shortName == null || shortName.trim().isEmpty()) ? roadName : shortName;
    }

    public String getColor() {
        return (color == null || color.trim().isEmpty()) ? "#1D4ED8" : color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getColorDark() {
        return (colorDark == null || colorDark.trim().isEmpty()) ? getColor() : colorDark;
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

    public LocalDate getWorkStart() {
        return workStart;
    }

    public void setWorkStart(LocalDate workStart) {
        this.workStart = workStart;
    }

    public LocalDate getWorkEnd() {
        return workEnd;
    }

    public void setWorkEnd(LocalDate workEnd) {
        this.workEnd = workEnd;
    }

    public String getWorkPeriod() {
        return workPeriod;
    }

    public void setWorkPeriod(String workPeriod) {
        this.workPeriod = workPeriod;
    }

    /**
     * 화면에 보여줄 공사기간 문자열.
     *
     * <p>{@code workPeriod} 가 있으면 그 값을 그대로, 없으면 시작·종료일로 만듭니다.
     * 둘 다 없으면 "미정".</p>
     */
    public String getWorkPeriodText() {
        if (workPeriod != null && !workPeriod.trim().isEmpty()) {
            return workPeriod.trim();
        }
        if (workStart != null && workEnd != null) {
            return workStart.format(DOT) + " ~ " + workEnd.format(DOT);
        }
        if (workStart != null) {
            return workStart.format(DOT) + " ~";
        }
        if (workEnd != null) {
            return "~ " + workEnd.format(DOT);
        }
        return "미정";
    }

    public String getConnectRoad() {
        return connectRoad;
    }

    public void setConnectRoad(String connectRoad) {
        this.connectRoad = connectRoad;
    }

    public String getContractor() {
        return contractor;
    }

    public void setContractor(String contractor) {
        this.contractor = contractor;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<RoadPoint> getPoints() {
        return points;
    }

    public void setPoints(List<RoadPoint> points) {
        this.points = (points == null) ? new ArrayList<RoadPoint>() : points;
    }

    public List<RoadSite> getSites() {
        return sites;
    }

    public void setSites(List<RoadSite> sites) {
        this.sites = (sites == null) ? new ArrayList<RoadSite>() : sites;
    }

    public List<RoadPhoto> getPhotos() {
        return photos;
    }

    public void setPhotos(List<RoadPhoto> photos) {
        this.photos = (photos == null) ? new ArrayList<RoadPhoto>() : photos;
    }

    /** 선형 점 개수. */
    public int getPointCount() {
        return points == null ? 0 : points.size();
    }

    /** 사진 매핑 지점 개수. */
    public int getSiteCount() {
        return sites == null ? 0 : sites.size();
    }

    /** 사진 총 장수. */
    public int getPhotoCount() {
        return photos == null ? 0 : photos.size();
    }

    /** 지도에서 그릴 수 있는 상태인지 (점 2개 이상). */
    public boolean isDrawable() {
        return getPointCount() >= 2;
    }

    public String getActiveText() {
        return active ? "공개" : "비공개";
    }

    /** 목록에서 공사기간 표기 (없으면 "미정"). */
    public String getWorkPeriodOrDash() {
        String p = getWorkPeriodText();
        return (p == null || p.isEmpty()) ? "미정" : p;
    }
}
