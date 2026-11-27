package kr.salzip.imjangwang.util;

import javax.servlet.http.HttpServletRequest;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 요청 파라미터·출력 관련 공통 유틸.
 */
public final class WebUtil {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");

    private WebUtil() {
    }

    /** trim 된 문자열. 없으면 def. */
    public static String str(HttpServletRequest req, String name, String def) {
        String v = req.getParameter(name);
        if (v == null) {
            return def;
        }
        v = v.trim();
        return v.isEmpty() ? def : v;
    }

    public static String str(HttpServletRequest req, String name) {
        return str(req, name, "");
    }

    public static int intParam(HttpServletRequest req, String name, int def) {
        String v = str(req, name, "");
        if (v.isEmpty()) {
            return def;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static long longParam(HttpServletRequest req, String name, long def) {
        String v = str(req, name, "");
        if (v.isEmpty()) {
            return def;
        }
        try {
            return Long.parseLong(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static long[] longParams(HttpServletRequest req, String name) {
        String[] values = req.getParameterValues(name);
        if (values == null) {
            return new long[0];
        }
        java.util.List<Long> out = new java.util.ArrayList<Long>();
        for (String v : values) {
            try {
                out.add(Long.parseLong(v.trim()));
            } catch (Exception ignore) {
                // skip
            }
        }
        long[] arr = new long[out.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }

    /** HTML 이스케이프 (XSS 방어). JSP 의 c:out 과 동일한 수준. */
    public static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** URL 쿼리스트링용 인코딩. */
    public static String url(String s) {
        if (s == null) {
            return "";
        }
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    /** 사용자 입력 → 안전한 slug (한글 유지, 공백은 -). */
    public static String slugify(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim().toLowerCase();
        s = s.replaceAll("[^0-9a-z\\uAC00-\\uD7A3\\s-]", "");
        s = s.replaceAll("\\s+", "-");
        s = s.replaceAll("-{2,}", "-");
        s = s.replaceAll("^-|-$", "");
        return s.isEmpty() ? "c" + System.currentTimeMillis() : s;
    }

    /** 검색어 하이라이트용 정규식 이스케이프. */
    public static String regexEsc(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("([\\\\.\\[\\]{}()*+?^$|])", "\\\\$1");
    }

    public static String fdate(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DATE);
    }

    public static String fdatetime(LocalDateTime dt) {
        return dt == null ? "" : dt.format(DATETIME);
    }

    public static String relative(LocalDateTime dt) {
        if (dt == null) {
            return "";
        }
        LocalDateTime now = LocalDateTime.now();
        long minutes = java.time.Duration.between(dt, now).toMinutes();
        if (minutes < 1) {
            return "방금";
        }
        if (minutes < 60) {
            return minutes + "분 전";
        }
        if (minutes < 60 * 24) {
            return (minutes / 60) + "시간 전";
        }
        long days = minutes / (60 * 24);
        if (days < 8) {
            return days + "일 전";
        }
        return dt.format(DATE);
    }

    public static String today() {
        return LocalDate.now().toString();
    }

    public static String stripTags(String html) {
        if (html == null) {
            return "";
        }
        return html.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
    }

    /** 요약문 자르기 (한글 기준 글자수). */
    public static String cut(String s, int n) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() <= n ? t : t.substring(0, n) + "…";
    }

    /** 썸네일 경로 → 실제 URL. 외부 http URL 이면 그대로, 파일이면 /media prefix. */
    public static String mediaUrl(String path) {
        if (path == null || path.trim().isEmpty()) {
            return "";
        }
        String p = path.trim();
        if (p.startsWith("http://") || p.startsWith("https://")) {
            return p;
        }
        if (p.startsWith("/")) {
            return p;
        }
        return AppConfig.uploadUrlPrefix() + "/" + p;
    }

    /** 클라이언트 IP (프록시 헤더 고려). */
    public static String clientIp(HttpServletRequest req) {
        String[] headers = {"CF-Connecting-IP", "X-Forwarded-For", "X-Real-IP"};
        for (String h : headers) {
            String v = req.getHeader(h);
            if (v != null && !v.trim().isEmpty()) {
                int comma = v.indexOf(',');
                return (comma > 0 ? v.substring(0, comma) : v).trim();
            }
        }
        return req.getRemoteAddr();
    }

    /** 잘못된 UTF-8 대체문자 제거. */
    public static String clean(String s) {
        return s == null ? null : s.replace("\u0000", "");
    }

    public static String encode(String s, String def) {
        return new String(s.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}
