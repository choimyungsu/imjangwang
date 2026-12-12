package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 구간 곡선 제어점 (iw_metro_path_point).
 *
 * <p>{@code segmentIndex} = 앞 역의 순서. 즉 0 이면 0번째 역과 1번째 역 사이 구간입니다.
 * 좌표는 절대 위경도이며, 화면에서 해당 구간의 상대좌표(t, perp)로 변환해 사용합니다.</p>
 */
public class MetroPathPoint implements Serializable {

    private static final long serialVersionUID = 1L;

    private long pointId;
    private long lineId;

    private int segmentIndex;
    private int pointIndex;

    private double lat;
    private double lng;

    public long getPointId() {
        return pointId;
    }

    public void setPointId(long pointId) {
        this.pointId = pointId;
    }

    public long getLineId() {
        return lineId;
    }

    public void setLineId(long lineId) {
        this.lineId = lineId;
    }

    public int getSegmentIndex() {
        return segmentIndex;
    }

    public void setSegmentIndex(int segmentIndex) {
        this.segmentIndex = segmentIndex;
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
}
