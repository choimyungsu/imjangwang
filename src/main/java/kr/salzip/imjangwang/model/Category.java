package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.WebUtil;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 계층형 카테고리. parent_id 자기참조로 N단계 확장 가능(운영은 3단계).
 */
public class Category implements Serializable {

    private static final long serialVersionUID = 1L;

    private long categoryId;
    private Long parentId;
    private String categoryName;
    private String categorySlug;
    private String description;
    private String thumbnailPath;

    private int depth = 1;
    private int sortOrder;

    private boolean active = true;
    private boolean monitoring;
    private boolean main;
    private boolean deleted;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 조회 보조 필드 (DB 컬럼 아님) ----
    private int contentCount;
    private String parentName;
    private List<Category> children = new ArrayList<Category>();
    private List<Category> ancestors = new ArrayList<Category>();

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategorySlug() {
        return categorySlug;
    }

    public void setCategorySlug(String categorySlug) {
        this.categorySlug = categorySlug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getThumbnailPath() {
        return thumbnailPath;
    }

    public void setThumbnailPath(String thumbnailPath) {
        this.thumbnailPath = thumbnailPath;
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

    public boolean isMonitoring() {
        return monitoring;
    }

    public void setMonitoring(boolean monitoring) {
        this.monitoring = monitoring;
    }

    public boolean isMain() {
        return main;
    }

    public void setMain(boolean main) {
        this.main = main;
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

    public int getContentCount() {
        return contentCount;
    }

    public void setContentCount(int contentCount) {
        this.contentCount = contentCount;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }

    public List<Category> getChildren() {
        return children;
    }

    public void setChildren(List<Category> children) {
        this.children = children;
    }

    public List<Category> getAncestors() {
        return ancestors;
    }

    public void setAncestors(List<Category> ancestors) {
        this.ancestors = ancestors;
    }

    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }

    public String getCreatedText() {
        return WebUtil.fdate(createdAt);
    }

    public String getThumbUrl() {
        return WebUtil.mediaUrl(thumbnailPath);
    }

    /** 관리자 목록에서 "도로 > 검단 " 형태로 표시. */
    public String getFullPath() {
        if (parentName == null || parentName.isEmpty()) {
            return categoryName;
        }
        return parentName + " > " + categoryName;
    }

    /** 하위 포함 개수 표기용. */
    public int totalDescendants() {
        int n = 0;
        if (children != null) {
            for (Category c : children) {
                n += 1 + c.totalDescendants();
            }
        }
        return n;
    }
}
