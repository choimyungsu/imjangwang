package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 환승 정보 (iw_metro_transfer).
 *
 * <p>한 역에 여러 개 붙을 수 있습니다. (예: 홍대입구 = 2호선·공항철도·경의중앙선 + 종점)</p>
 */
public class MetroTransfer implements Serializable {

    private static final long serialVersionUID = 1L;

    private long transferId;
    private long stationId;

    private String transferName;
    private String transferColor;
    private int sortOrder;

    public long getTransferId() {
        return transferId;
    }

    public void setTransferId(long transferId) {
        this.transferId = transferId;
    }

    public long getStationId() {
        return stationId;
    }

    public void setStationId(long stationId) {
        this.stationId = stationId;
    }

    public String getTransferName() {
        return transferName;
    }

    public void setTransferName(String transferName) {
        this.transferName = transferName;
    }

    public String getTransferColor() {
        return transferColor;
    }

    public void setTransferColor(String transferColor) {
        this.transferColor = transferColor;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
