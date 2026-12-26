package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.HtmlSanitizer;
import kr.salzip.imjangwang.util.WebUtil;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 자료 (iw_doc).
 *
 * <p>HTML 문서 1건. {@code htmlBody} 는 업로드한 HTML 원문을 살균해 저장한 값이며,
 * 관리자 화면에서 다시 열어 편집할 수 있습니다.</p>
 */
public class Doc implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private long docId;
    private Long folderId;
    private String title;
    private String summary;
    private String htmlBody;

    private String status = "PUBLISHED";
    private String sourceName;
    private String sourceUrl;

    private long authorId;
    private long viewCount;
    private int sortOrder;
    private boolean deleted;

    /** 노출 옵션 (iw_content 의 is_featured / is_notice / is_main 과 동일한 의미). */
    private boolean featured;
    private boolean notice;
    private boolean main;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- 조회 보조 필드 (DB 컬럼 아님) ----
    private String folderName;
    private String authorName;

    public long getDocId() {
        return docId;
    }

    public void setDocId(long docId) {
        this.docId = docId;
    }

    public Long getFolderId() {
        return folderId;
    }

    public void setFolderId(Long folderId) {
        this.folderId = folderId;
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

    public String getHtmlBody() {
        return htmlBody;
    }

    public void setHtmlBody(String htmlBody) {
        this.htmlBody = htmlBody;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(long authorId) {
        this.authorId = authorId;
    }

    public long getViewCount() {
        return viewCount;
    }

    public void setViewCount(long viewCount) {
        this.viewCount = viewCount;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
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

    public String getFolderName() {
        return folderName;
    }

    public void setFolderName(String folderName) {
        this.folderName = folderName;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public boolean isPublished() {
        return "PUBLISHED".equals(status);
    }

    public String getStatusLabel() {
        if ("PUBLISHED".equals(status)) {
            return "공개";
        }
        if ("DRAFT".equals(status)) {
            return "임시저장";
        }
        if ("PRIVATE".equals(status)) {
            return "비공개";
        }
        return status == null ? "" : status;
    }

    public String getUpdatedText() {
        return updatedAt == null ? "" : updatedAt.format(DT);
    }

    public String getUpdatedDateText() {
        return updatedAt == null ? "" : updatedAt.format(D);
    }

    /** 공개 화면 주소. */
    public String getUrl() {
        return "/archive?doc=" + docId;
    }

    /** 요약이 없으면 본문 HTML 에서 텍스트를 추출합니다 (최대 120자). */
    public String getSummaryOrBody() {
        if (summary != null && !summary.trim().isEmpty()) {
            return summary;
        }
        String text = HtmlSanitizer.docText(htmlBody);
        if (text == null || text.trim().isEmpty()) {
            text = WebUtil.stripTags(htmlBody);
        }
        return WebUtil.cut(text, 120);
    }
}
