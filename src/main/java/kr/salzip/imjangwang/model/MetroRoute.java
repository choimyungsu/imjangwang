package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 운행 계통 (iw_metro_route).
 *
 * <p>GTX-D 처럼 Y자로 갈라지는 노선은 역 목록이 하나의 직선이 아닙니다.
 * 그래서 "노선 1개" 안에 여러 개의 운행 계통을 두고,
 * 계통마다 <b>어떤 역을 어떤 순서로</b> 지나는지를 따로 저장합니다.</p>
 *
 * <pre>
 *   인천공항 ─┐
 *             ├─ 김포공항 ─ … ─ 삼성 ─┬─ 잠실 …
 *   김포     ─┘                        └─ 수서 …
 * </pre>
 *
 * <p>역 자체는 {@link MetroStation} 에 노선당 한 번만 등록되고,
 * 계통은 그 역을 순서대로 가리키기만 합니다.
 * 계통을 하나도 등록하지 않으면 기존처럼 단일 직선 노선으로 그립니다.</p>
 */
public class MetroRoute implements Serializable {

    private static final long serialVersionUID = 1L;

    private long routeId;
    private long lineId;

    /** 관리자 화면 식별자 (예: a, b). 노선 안에서만 유일하면 됩니다. */
    private String routeCode;
    /** 탭·전광판에 보이는 이름 (예: 인천공항~하남). */
    private String routeName;
    /** 계통 배지 (비우면 노선 배지 사용). */
    private String badge;

    private int sortOrder;
    /** 대표 계통이면 탭에서 기본 선택됩니다. */
    private boolean primary;

    /** 이 계통이 지나는 역 (순서대로). */
    private List<MetroStation> stations = new ArrayList<MetroStation>();

    public long getRouteId() {
        return routeId;
    }

    public void setRouteId(long routeId) {
        this.routeId = routeId;
    }

    public long getLineId() {
        return lineId;
    }

    public void setLineId(long lineId) {
        this.lineId = lineId;
    }

    public String getRouteCode() {
        return routeCode;
    }

    public void setRouteCode(String routeCode) {
        this.routeCode = routeCode;
    }

    public String getRouteName() {
        return routeName;
    }

    public void setRouteName(String routeName) {
        this.routeName = routeName;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public boolean isPrimary() {
        return primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    public List<MetroStation> getStations() {
        return stations;
    }

    public void setStations(List<MetroStation> stations) {
        this.stations = stations == null ? new ArrayList<MetroStation>() : stations;
    }

    // ------------------------------------------------------------------
    //  화면 표시용 파생 값
    // ------------------------------------------------------------------

    /** 계통 이름 (없으면 코드). */
    public String getNameOrCode() {
        if (routeName != null && !routeName.trim().isEmpty()) {
            return routeName.trim();
        }
        return routeCode == null ? "" : routeCode;
    }

    /** 첫 역 이름. */
    public String getFirstStationName() {
        return stations.isEmpty() ? "" : stations.get(0).getStationName();
    }

    /** 마지막 역 이름. */
    public String getLastStationName() {
        return stations.isEmpty() ? "" : stations.get(stations.size() - 1).getStationName();
    }

    /** "첫역 → 끝역" 요약. */
    public String getSummary() {
        if (stations.isEmpty()) {
            return "";
        }
        if (stations.size() == 1) {
            return getFirstStationName();
        }
        return getFirstStationName() + " → " + getLastStationName();
    }

    public int getStationCount() {
        return stations.size();
    }
}
