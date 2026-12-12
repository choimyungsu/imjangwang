package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 도로 선형 좌표 1점 (iw_road_point).
 *
 * <p>지도에서 클릭해 그린 점을 순서대로 저장합니다.
 * 전철노선의 역과 달리 이름이 없고 <b>순수 선형</b>입니다.</p>
 */
public class RoadPoint implements Serializable {

    private static final long serialVersionUID = 1L;

    private long pointId;
    private long roadId;

    private int pointIndex;

    private double lat;
    private double lng;

    public long getPointId() {
        return pointId;
    }

    public void setPointId(long pointId) {
        this.pointId = pointId;
    }

    public long getRoadId() {
        return roadId;
    }

    public void setRoadId(long roadId) {
        this.roadId = roadId;
    }

    public int getPointIndex() {
        return pointIndex;
    }

    public void setPointIndex(int pointIndex) {
        this.pointIndex = pointIndex;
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
}
