package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.WebUtil;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 콘텐츠 첨부 파일 (사진 / PDF).
 */
public class ContentFile implements Serializable {

    private static final long serialVersionUID = 1L;

    private long fileId;
    private long contentId;

    private String originalName;
    private String storedName;
    private String filePath;

    private String mimeType;
    private long fileSize;

    private String fileType;
    private int sortOrder;

    private LocalDateTime createdAt;

    public long getFileId() {
        return fileId;
    }

    public void setFileId(long fileId) {
        this.fileId = fileId;
    }

    public long getContentId() {
        return contentId;
    }

    public void setContentId(long contentId) {
        this.contentId = contentId;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getStoredName() {
        return storedName;
    }

    public void setStoredName(String storedName) {
        this.storedName = storedName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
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

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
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

    public String getUrl() {
        return WebUtil.mediaUrl(filePath);
    }

    public boolean isImage() {
        if ("IMAGE".equalsIgnoreCase(fileType)) {
            return true;
        }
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

    /** 원본 파일명에서 확장자만 */
    public String getExtension() {
        if (originalName == null) {
            return "";
        }
        int i = originalName.lastIndexOf('.');
        return i < 0 ? "" : originalName.substring(i + 1).toUpperCase();
    }
}
