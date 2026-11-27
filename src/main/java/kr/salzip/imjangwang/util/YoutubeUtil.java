package kr.salzip.imjangwang.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * YouTube URL → 영상 ID 추출 및 안전한 임베드 URL 생성.
 * 허용된 도메인(youtube.com, youtu.be, youtube-nocookie.com)만 인정합니다.
 */
public final class YoutubeUtil {

    private static final Pattern[] PATTERNS = {
            Pattern.compile("(?:youtube\\.com/watch\\?(?:.*&)?v=)([A-Za-z0-9_-]{11})"),
            Pattern.compile("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
            Pattern.compile("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})"),
            Pattern.compile("(?:youtube\\.com/shorts/)([A-Za-z0-9_-]{11})"),
            Pattern.compile("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
            Pattern.compile("^([A-Za-z0-9_-]{11})$")
    };

    private YoutubeUtil() {
    }

    /** URL 또는 ID 에서 11자리 영상 ID 추출. 실패 시 null. */
    public static String extractVideoId(String urlOrId) {
        if (urlOrId == null) {
            return null;
        }
        String s = urlOrId.trim();
        if (s.isEmpty()) {
            return null;
        }
        for (Pattern p : PATTERNS) {
            Matcher m = p.matcher(s);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }

    public static boolean isValidVideoId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]{11}");
    }

    /** 개인정보 보호 임베드 (youtube-nocookie). */
    public static String embedUrl(String videoId) {
        return isValidVideoId(videoId)
                ? "https://www.youtube-nocookie.com/embed/" + videoId + "?rel=0"
                : "";
    }

    public static String watchUrl(String videoId) {
        return isValidVideoId(videoId) ? "https://www.youtube.com/watch?v=" + videoId : "";
    }

    /** 썸네일 (고화질 → 실패 시 hqdefault 로 폴백하는 img onerror 사용). */
    public static String thumbnail(String videoId) {
        return isValidVideoId(videoId) ? "https://i.ytimg.com/vi/" + videoId + "/maxresdefault.jpg" : "";
    }

    public static String thumbFallback(String videoId) {
        return isValidVideoId(videoId) ? "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg" : "";
    }

    /**
     * 외부 URL 안전성 검사 (iframe/링크용). http(s) 만 허용, javascript: 등 차단.
     */
    public static boolean isSafeUrl(String url) {
        if (url == null) {
            return false;
        }
        String u = url.trim().toLowerCase();
        return u.startsWith("http://") || u.startsWith("https://");
    }
}
