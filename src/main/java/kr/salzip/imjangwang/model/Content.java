package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.WebUtil;
import kr.salzip.imjangwang.util.YoutubeUtil;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 모든 유형을 담는 콘텐츠 기본 모델.
 * content_type : POST | YOUTUBE | IMAGE | GALLERY | LINK | DOCUMENT
 * status       : DRAFT | PUBLISHED | PRIVATE | DELETED
 */
public class Content implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_POST = "POST";
    public static final String TYPE_YOUTUBE = "YOUTUBE";
    public static final String TYPE_IMAGE = "IMAGE";
    public static final String TYPE_GALLERY = "GALLERY";
    public static final String TYPE_LINK = "LINK";
    public static final String TYPE_DOCUMENT = "DOCUMENT";

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_PRIVATE = "PRIVATE";
    public static final String STATUS_DELETED = "DELETED";

    private long contentId;
    private String title;
    private String summary;
    private String body;

    private String contentType = TYPE_POST;
    private String thumbnailPath;

    private String sourceName;
    private String sourceUrl;

    private String status = STATUS_DRAFT;

    private boolean featured;
    private boolean notice;
    private boolean main;

    private long viewCount;
    private long authorId;
    private String authorName;

    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 조회 보조 ----
    private List<Category> categories = new ArrayList<Category>();
    private List<ContentFile> files = new ArrayList<ContentFile>();
    private List<ContentLink> links = new ArrayList<ContentLink>();
    private List<Tag> tags = new ArrayList<Tag>();
    private String primarySlug;
    private String primaryName;

    public long getContentId() {
        return contentId;
    }

    public void setContentId(long contentId) {
        this.contentId = contentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getThumbnailPath() {
        return thumbnailPath;
    }

    public void setThumbnailPath(String thumbnailPath) {
        this.thumbnailPath = thumbnailPath;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isFeatured() {
        return featured;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }

    public boolean isNotice() {
        return notice;
    }

    public void setNotice(boolean notice) {
        this.notice = notice;
    }

    public boolean isMain() {
        return main;
    }

    public void setMain(boolean main) {
        this.main = main;
    }

    public long getViewCount() {
        return viewCount;
    }

    public void setViewCount(long viewCount) {
        this.viewCount = viewCount;
    }

    public long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(long authorId) {
        this.authorId = authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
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

    public List<Category> getCategories() {
        return categories;
    }

    public void setCategories(List<Category> categories) {
        this.categories = categories;
    }

    public List<ContentFile> getFiles() {
        return files;
    }

    public void setFiles(List<ContentFile> files) {
        this.files = files;
    }

    public List<ContentLink> getLinks() {
        return links;
    }

    public void setLinks(List<ContentLink> links) {
        this.links = links;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public void setTags(List<Tag> tags) {
        this.tags = tags;
    }

    public String getPrimarySlug() {
        return primarySlug;
    }

    public void setPrimarySlug(String primarySlug) {
        this.primarySlug = primarySlug;
    }

    public String getPrimaryName() {
        return primaryName;
    }

    public void setPrimaryName(String primaryName) {
        this.primaryName = primaryName;
    }

    // ================= 표시용 헬퍼 =================

    public String getPublishedText() {
        return WebUtil.fdate(publishedAt != null ? publishedAt : createdAt);
    }

    public String getPublishedDateTimeText() {
        return WebUtil.fdatetime(publishedAt != null ? publishedAt : createdAt);
    }

    public String getUpdatedText() {
        return WebUtil.fdatetime(updatedAt);
    }

    /** datetime-local 입력 값 형식 (yyyy-MM-dd'T'HH:mm). */
    public String getPublishedInput() {
        LocalDateTime dt = publishedAt;
        if (dt == null) {
            return "";
        }
        return dt.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
    }

    public String getRelativeText() {
        return WebUtil.relative(publishedAt != null ? publishedAt : createdAt);
    }

    public String getViewText() {
        if (viewCount >= 10000) {
            return String.format("%.1f만", viewCount / 10000.0);
        }
        return String.valueOf(viewCount);
    }

    /** 유형 한글 라벨 */
    public String getTypeLabel() {
        return typeLabel(contentType);
    }

    public static String typeLabel(String type) {
        if (type == null) {
            return "게시글";
        }
        if (TYPE_YOUTUBE.equals(type)) {
            return "영상";
        }
        if (TYPE_IMAGE.equals(type)) {
            return "사진";
        }
        if (TYPE_GALLERY.equals(type)) {
            return "갤러리";
        }
        if (TYPE_LINK.equals(type)) {
            return "외부자료";
        }
        if (TYPE_DOCUMENT.equals(type)) {
            return "문서";
        }
        return "게시글";
    }

    public String getStatusLabel() {
        if (STATUS_PUBLISHED.equals(status)) {
            return "게시중";
        }
        if (STATUS_PRIVATE.equals(status)) {
            return "비공개";
        }
        if (STATUS_DELETED.equals(status)) {
            return "삭제";
        }
        return "임시저장";
    }

    /** 대표 썸네일 URL. 유튜브는 영상 썸네일로 대체. */
    public String getThumbUrl() {
        String url = WebUtil.mediaUrl(thumbnailPath);
        if (!url.isEmpty()) {
            return url;
        }
        ContentLink yt = getYoutubeLink();
        if (yt != null) {
            return yt.getThumbUrl();
        }
        return "";
    }

    public boolean isHasThumb() {
        return !getThumbUrl().isEmpty();
    }

    /** 첫 번째 유튜브 링크 */
    public ContentLink getYoutubeLink() {
        if (links == null) {
            return null;
        }
        for (ContentLink l : links) {
            if ("YOUTUBE".equals(l.getLinkType()) && YoutubeUtil.isValidVideoId(l.getVideoId())) {
                return l;
            }
        }
        return null;
    }

    public boolean isYoutube() {
        return TYPE_YOUTUBE.equals(contentType) && getYoutubeLink() != null;
    }

    /** 갤러리/이미지 파일만 */
    public List<ContentFile> getImageFiles() {
        List<ContentFile> out = new ArrayList<ContentFile>();
        if (files != null) {
            for (ContentFile f : files) {
                if (f.isImage()) {
                    out.add(f);
                }
            }
        }
        return out;
    }

    /** PDF 등 문서 파일만 */
    public List<ContentFile> getDocumentFiles() {
        List<ContentFile> out = new ArrayList<ContentFile>();
        if (files != null) {
            for (ContentFile f : files) {
                if (!f.isImage()) {
                    out.add(f);
                }
            }
        }
        return out;
    }

    public String getSummaryOrBody() {
        if (summary != null && !summary.trim().isEmpty()) {
            return summary;
        }
        return WebUtil.cut(WebUtil.stripTags(body), 160);
    }

    public String getUrl() {
        return "/content/" + contentId;
    }

    public String getCategorySlugsCsv() {
        StringBuilder sb = new StringBuilder();
        for (Category c : categories) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(c.getCategorySlug());
        }
        return sb.toString();
    }

    public String getTagNamesCsv() {
        StringBuilder sb = new StringBuilder();
        for (Tag t : tags) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(t.getTagName());
        }
        return sb.toString();
    }

    public String getCategoryIdsCsv() {
        StringBuilder sb = new StringBuilder();
        for (Category c : categories) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(c.getCategoryId());
        }
        return sb.toString();
    }
}
