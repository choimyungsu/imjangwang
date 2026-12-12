package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 사진 매핑 지점 (iw_road_site).
 *
 * <p>도로 위의 지정 위치입니다. 이 지점마다 기간대별로 사진을 여러 장 붙입니다.
 * 예: "대장교 남측" 지점에 2026-01 사진 3장 + 2026-05 사진 5장.</p>
 */
public class RoadSite implements Serializable {

    private static final long serialVersionUID = 1L;

    private long siteId;
    private long roadId;

    private String siteCode;
    private String siteName;

    private double lat;
    private double lng;

    private String address;
    private String connectRoad;

    private int sortOrder;
    private LocalDateTime createdAt;

    // ---- 조립용 ----
    /** 이 지점에 매핑된 사진 (기간대 → 정렬 순). */
    private List<RoadPhoto> photos = new ArrayList<RoadPhoto>();

    public long getSiteId() {
        return siteId;
    }

    public void setSiteId(long siteId) {
        this.siteId = siteId;
    }

    public long getRoadId() {
        return roadId;
    }

    public void setRoadId(long roadId) {
        this.roadId = roadId;
    }

    public String getSiteCode() {
        return siteCode;
    }

    public void setSiteCode(String siteCode) {
        this.siteCode = siteCode;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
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

    public String getLatText() {
        return String.format("%.6f", lat);
    }

    public String getLngText() {
        return String.format("%.6f", lng);
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getConnectRoad() {
        return connectRoad;
    }

    public void setConnectRoad(String connectRoad) {
        this.connectRoad = connectRoad;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<RoadPhoto> getPhotos() {
        return photos;
    }

    public void setPhotos(List<RoadPhoto> photos) {
        this.photos = (photos == null) ? new ArrayList<RoadPhoto>() : photos;
    }

    /** 표시용 이름 (없으면 코드). */
    public String getSiteNameOrCode() {
        if (siteName != null && !siteName.trim().isEmpty()) {
            return siteName;
        }
        return siteCode == null ? "" : siteCode;
    }

    public int getPhotoCount() {
        return photos == null ? 0 : photos.size();
    }

    /**
     * 이 지점이 가진 기간대 목록 (중복 제거, 정렬 유지).
     *
     * <p>사진이 없는 지점은 빈 목록을 돌려줍니다.</p>
     */
    public List<String> getPeriodLabels() {
        List<String> out = new ArrayList<String>();
        if (photos == null) {
            return out;
        }
        for (RoadPhoto p : photos) {
            String label = p.getPeriodLabel();
            if (label == null || label.isEmpty()) {
                continue;
            }
            if (!out.contains(label)) {
                out.add(label);
            }
        }
        return out;
    }

    /** 대표 사진 (첫 번째). 없으면 null. */
    public RoadPhoto getFirstPhoto() {
        return (photos == null || photos.isEmpty()) ? null : photos.get(0);
    }
}
