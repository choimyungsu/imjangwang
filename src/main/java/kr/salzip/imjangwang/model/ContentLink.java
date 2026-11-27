package kr.salzip.imjangwang.model;

import kr.salzip.imjangwang.util.YoutubeUtil;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 콘텐츠에 연결된 유튜브 / 외부 링크.
 */
public class ContentLink implements Serializable {

    private static final long serialVersionUID = 1L;

    private long linkId;
    private long contentId;

    private String linkType = "EXTERNAL"; // YOUTUBE | EXTERNAL
    private String linkUrl;

    private String videoId;
    private String linkTitle;

    private LocalDateTime createdAt;

    public long getLinkId() {
        return linkId;
    }

    public void setLinkId(long linkId) {
        this.linkId = linkId;
    }

    public long getContentId() {
        return contentId;
    }

    public void setContentId(long contentId) {
        this.contentId = contentId;
    }

    public String getLinkType() {
        return linkType;
    }

    public void setLinkType(String linkType) {
        this.linkType = linkType;
    }

    public String getLinkUrl() {
        return linkUrl;
    }

    public void setLinkUrl(String linkUrl) {
        this.linkUrl = linkUrl;
    }

    public String getVideoId() {
        return videoId;
    }

    public void setVideoId(String videoId) {
        this.videoId = videoId;
    }

    public String getLinkTitle() {
        return linkTitle;
    }

    public void setLinkTitle(String linkTitle) {
        this.linkTitle = linkTitle;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isYoutube() {
        return "YOUTUBE".equals(linkType);
    }

    public String getEmbedUrl() {
        return YoutubeUtil.embedUrl(videoId);
    }

    public String getThumbUrl() {
        return YoutubeUtil.thumbnail(videoId);
    }

    public String getThumbFallbackUrl() {
        return YoutubeUtil.thumbFallback(videoId);
    }

    public String getSafeUrl() {
        return YoutubeUtil.isSafeUrl(linkUrl) ? linkUrl : "";
    }

    public String getDomain() {
        if (linkUrl == null) {
            return "";
        }
        try {
            java.net.URL u = new java.net.URL(linkUrl);
            String host = u.getHost();
            return host == null ? "" : host.replaceFirst("^www\\.", "");
        } catch (Exception e) {
            return "";
        }
    }

    public String getDisplayTitle() {
        if (linkTitle != null && !linkTitle.trim().isEmpty()) {
            return linkTitle;
        }
        return getDomain().isEmpty() ? linkUrl : getDomain();
    }
}
