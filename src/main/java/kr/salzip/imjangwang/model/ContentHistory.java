package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.WebUtil;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 콘텐츠 변경 이력 (타임라인 표시용).
 */
public class ContentHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    private long historyId;
    private long contentId;
    private long adminId;
    private String adminName;

    private String changeType;
    private String oldTitle;
    private String newTitle;
    private String oldBody;
    private String newBody;

    private LocalDateTime createdAt;

    public long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(long historyId) {
        this.historyId = historyId;
    }

    public long getContentId() {
        return contentId;
    }

    public void setContentId(long contentId) {
        this.contentId = contentId;
    }

    public long getAdminId() {
        return adminId;
    }

    public void setAdminId(long adminId) {
        this.adminId = adminId;
    }

    public String getAdminName() {
        return adminName;
    }

    public void setAdminName(String adminName) {
        this.adminName = adminName;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public String getOldTitle() {
        return oldTitle;
    }

    public void setOldTitle(String oldTitle) {
        this.oldTitle = oldTitle;
    }

    public String getNewTitle() {
        return newTitle;
    }

    public void setNewTitle(String newTitle) {
        this.newTitle = newTitle;
    }

    public String getOldBody() {
        return oldBody;
    }

    public void setOldBody(String oldBody) {
        this.oldBody = oldBody;
    }

    public String getNewBody() {
        return newBody;
    }

    public void setNewBody(String newBody) {
        this.newBody = newBody;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedText() {
        return WebUtil.fdatetime(createdAt);
    }

    public String getChangeLabel() {
        if ("CREATE".equals(changeType)) {
            return "최초 등록";
        }
        if ("UPDATE".equals(changeType)) {
            return "내용 수정";
        }
        if ("PUBLISH".equals(changeType)) {
            return "게시";
        }
        if ("STATUS".equals(changeType)) {
            return "상태 변경";
        }
        if ("DELETE".equals(changeType)) {
            return "삭제";
        }
        return "변경";
    }

    public boolean isTitleChanged() {
        return newTitle != null && !newTitle.equals(oldTitle);
    }
}
