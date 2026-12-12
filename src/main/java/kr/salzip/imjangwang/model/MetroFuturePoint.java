package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 장래 연장 점선 좌표 (iw_metro_future_point).
 *
 * <p>기점(또는 종점) 역 기준 <b>상대 오프셋</b>입니다.
 * 화면에서는 anchor 역의 위경도에 더해 실제 좌표를 구합니다.</p>
 */
public class MetroFuturePoint implements Serializable {

    private static final long serialVersionUID = 1L;

    private long pointId;
    private long lineId;

    private int pointIndex;
    private double dLat;
    private double dLng;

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

    public int getPointIndex() {
        return pointIndex;
    }

    public void setPointIndex(int pointIndex) {
        this.pointIndex = pointIndex;
    }

    public double getDLat() {
        return dLat;
    }

    public void setDLat(double dLat) {
        this.dLat = dLat;
    }

    public double getDLng() {
        return dLng;
    }

    public void setDLng(double dLng) {
        this.dLng = dLng;
    }
}
