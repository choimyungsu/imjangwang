package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.WebUtil;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 위치별 사진 (iw_road_photo).
 *
 * <p>실제 파일은 업로드 폴더(upload.base.dir)에 저장되고,
 * DB 에는 상대경로({@code file_path})만 기록합니다.
 * 화면에서는 {@code /media/{file_path}} 로 내려갑니다.</p>
 *
 * <p>{@code period_label} 은 <b>기간대</b>입니다. 같은 지점·같은 기간대에
 * 여러 장을 넣을 수 있어, 공사 진행 과정을 시기별로 비교할 수 있습니다.</p>
 */
public class RoadPhoto implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DOT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private long photoId;
    private long roadId;
    private long siteId;

    private String periodLabel;
    private LocalDate takenAt;
    private String caption;

    private String filePath;
    private String originalName;
    private String mimeType;
    private long fileSize;

    private int sortOrder;
    private LocalDateTime createdAt;

    public long getPhotoId() {
        return photoId;
    }

    public void setPhotoId(long photoId) {
        this.photoId = photoId;
    }

    public long getRoadId() {
        return roadId;
    }

    public void setRoadId(long roadId) {
        this.roadId = roadId;
    }

    public long getSiteId() {
        return siteId;
    }

    public void setSiteId(long siteId) {
        this.siteId = siteId;
    }

    public String getPeriodLabel() {
        return periodLabel == null ? "" : periodLabel;
    }

    public void setPeriodLabel(String periodLabel) {
        this.periodLabel = periodLabel;
    }

    public LocalDate getTakenAt() {
        return takenAt;
    }

    public void setTakenAt(LocalDate takenAt) {
        this.takenAt = takenAt;
    }

    /** 촬영일 표기 (없으면 빈 문자열). */
    public String getTakenAtText() {
        return takenAt == null ? "" : takenAt.format(DOT);
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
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

    /** 웹 경로 (컨텍스트 제외, 예: /media/2026/12/abc.jpg). */
    public String getUrl() {
        return WebUtil.mediaUrl(filePath);
    }

    public boolean isImage() {
        String m = mimeType == null ? "" : mimeType.toLowerCase();
        if (m.startsWith("image/")) {
            return true;
        }
        String n = originalName == null ? "" : originalName.toLowerCase();
        return n.matches(".*\\.(jpg|jpeg|png|gif|webp)$");
    }

    public String getSizeText() {
        if (fileSize < 1024) {
            return fileSize + " B";
        }
        if (fileSize < 1024 * 1024) {
            return String.format("%.0f KB", fileSize / 1024.0);
        }
        return String.format("%.1f MB", fileSize / (1024.0 * 1024.0));
    }

    /** 사진 설명이 없을 때 대체 문구 (파일명). */
    public String getCaptionOrName() {
        if (caption != null && !caption.trim().isEmpty()) {
            return caption.trim();
        }
        return originalName == null ? "사진" : originalName;
    }
}
