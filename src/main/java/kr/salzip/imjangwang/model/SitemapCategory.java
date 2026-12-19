package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 사이트맵 화면(／sitemap)용 분야 노드.
 *
 * <p>카테고리 트리를 전개 순서(루트 → 하위)의 평면 목록으로 펼쳐 두고
 * 화면에서는 {@code level} 로 들여쓰기만 합니다. (JSP 는 JSTL 반복만 사용)</p>
 */
public class SitemapCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    private long categoryId;
    private String name;
    private String slug;
    private String description;
    private boolean monitoring;

    /** 0 = 최상위 분야, 1 = 하위, 2 = 하위의 하위 … */
    private int level;

    /** 이 분야에 직접 연결된 공개 콘텐츠 수. */
    private int ownCount;

    /** 하위 분야까지 합친 공개 콘텐츠 수. */
    private int totalCount;

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isMonitoring() {
        return monitoring;
    }

    public void setMonitoring(boolean monitoring) {
        this.monitoring = monitoring;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getOwnCount() {
        return ownCount;
    }

    public void setOwnCount(int ownCount) {
        this.ownCount = ownCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    /** 화면 링크 — 모니터링 주제는 /topic/, 일반 분야는 /category/. */
    public String getUrl() {
        return (monitoring ? "/topic/" : "/category/") + (slug == null ? "" : slug);
    }
}
