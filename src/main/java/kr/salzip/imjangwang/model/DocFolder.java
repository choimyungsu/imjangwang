package kr.salzip.imjangwang.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 자료 폴더 (iw_doc_folder).
 *
 * <p>자기참조 parent_id 로 N단계 트리를 이룹니다.
 * 공개 화면 /docs 좌측 트리와 관리자 /admin/docs 트리에서 사용합니다.</p>
 */
public class DocFolder implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    private long folderId;
    private Long parentId;
    private String folderName;
    private String description;
    private int depth = 1;
    private int sortOrder;
    private boolean active = true;
    private boolean deleted;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 조회 보조 필드 (DB 컬럼 아님) ----
    /** 이 폴더에 직접 속한 자료 수(공개 기준). */
    private int docCount;
    /** 하위 폴더를 포함한 공개 자료 수. */
    private int totalDocCount;
    /** 부모 폴더명 (관리자 화면 표시용). */
    private String parentName;
    private List<DocFolder> children = new ArrayList<DocFolder>();

    public long getFolderId() {
        return folderId;
    }

    public void setFolderId(long folderId) {
        this.folderId = folderId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getFolderName() {
        return folderName;
    }

    public void setFolderName(String folderName) {
        this.folderName = folderName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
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

    public int getDocCount() {
        return docCount;
    }

    public void setDocCount(int docCount) {
        this.docCount = docCount;
    }

    public int getTotalDocCount() {
        return totalDocCount;
    }

    public void setTotalDocCount(int totalDocCount) {
        this.totalDocCount = totalDocCount;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }

    public List<DocFolder> getChildren() {
        return children;
    }

    public void setChildren(List<DocFolder> children) {
        this.children = children;
    }

    public String getUpdatedText() {
        return updatedAt == null ? "" : updatedAt.format(DT);
    }
}
