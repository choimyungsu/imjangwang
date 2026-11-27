package kr.salzip.imjangwang.util;

import javax.servlet.http.Part;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.Locale;

/**
 * multipart 업로드 헬퍼 (Servlet 3.0 호환).
 *
 * <p>{@code Part.getSubmittedFileName()} 은 <b>Servlet 3.1</b> 에서 추가된 API 입니다.
 * Cafe24 는 Tomcat 8.5 / Servlet 3.0 환경이므로 사용할 수 없습니다.
 * 이 클래스는 {@code Part.getHeader("content-disposition")} 을 직접 파싱해
 * 업로드된 원본 파일명을 얻습니다.</p>
 *
 * <p>지원 형식</p>
 * <ul>
 *   <li>{@code filename="photo.jpg"} — 일반 브라우저</li>
 *   <li>{@code filename*=UTF-8''%ED%95%9C%EA%B8%80.jpg} — RFC 5987 (한글 파일명)</li>
 * </ul>
 *
 * @see <a href="https://www.rfc-editor.org/rfc/rfc7578">RFC 7578 (multipart/form-data)</a>
 * @see <a href="https://www.rfc-editor.org/rfc/rfc5987">RFC 5987 (ext-value)</a>
 */
public final class MultipartUtil {

    private MultipartUtil() {
    }

    /**
     * Part 의 원본 파일명을 반환합니다.
     *
     * @return 파일명, 파일 파트가 아니면 {@code null}
     */
    public static String getSubmittedFileName(Part part) {
        if (part == null) {
            return null;
        }
        String cd = part.getHeader("content-disposition");
        return parseFileName(cd);
    }

    /**
     * Content-Disposition 헤더 값에서 파일명을 파싱합니다.
     *
     * @param contentDisposition 예: {@code form-data; name="files"; filename="a.jpg"}
     * @return 파일명(경로 제거 후), 없으면 {@code null}
     */
    public static String parseFileName(String contentDisposition) {
        if (contentDisposition == null || contentDisposition.trim().isEmpty()) {
            return null;
        }
        String cd = contentDisposition;

        // 1순위: RFC 5987 filename*=UTF-8''... (비ASCII 파일명의 표준 방식)
        String encoded = extParameter(cd, "filename*");
        if (encoded != null && !encoded.isEmpty()) {
            String decoded = decodeExtValue(encoded);
            if (decoded != null && !decoded.isEmpty()) {
                return stripPath(decoded);
            }
        }

        // 2순위: filename="..."
        String plain = quotedParameter(cd, "filename");
        if (plain != null && !plain.isEmpty()) {
            return stripPath(plain);
        }
        return null;
    }

    /**
     * 브라우저별로 섞여 들어오는 전체 경로(C:\fakepath\a.jpg, /tmp/a.jpg)를 제거합니다.
     */
    public static String stripPath(String name) {
        if (name == null) {
            return null;
        }
        String n = name.replace('\\', '/');
        int slash = n.lastIndexOf('/');
        if (slash >= 0) {
            n = n.substring(slash + 1);
        }
        // IE 가 보내는 따옴표 잔여물 제거
        n = n.trim();
        if (n.length() >= 2 && n.charAt(0) == '"' && n.charAt(n.length() - 1) == '"') {
            n = n.substring(1, n.length() - 1);
        }
        return n;
    }

    /**
     * {@code charset'language'percent-encoded} 형식(RFC 5987)을 디코딩합니다.
     * charset 이 없으면 UTF-8 로 간주합니다.
     */
    private static String decodeExtValue(String value) {
        String charset = "UTF-8";
        String text = value;

        int first = value.indexOf('\'');
        if (first > 0) {
            int second = value.indexOf('\'', first + 1);
            if (second > first) {
                String cs = value.substring(0, first).trim();
                if (!cs.isEmpty()) {
                    charset = cs;
                }
                // language 태그는 사용하지 않음 (filename* 의 중간값)
                text = value.substring(second + 1);
            }
        }
        try {
            return URLDecoder.decode(text, charset);
        } catch (UnsupportedEncodingException | IllegalArgumentException e) {
            return null;
        }
    }

    /** {@code filename="값"} 형태의 파라미터를 추출합니다 (따옴표/비따옴표 모두). */
    private static String quotedParameter(String cd, String param) {
        String lower = cd.toLowerCase(Locale.ROOT);
        String needle = param.toLowerCase(Locale.ROOT);
        int idx = lower.indexOf(needle);
        while (idx >= 0) {
            // filename* 나 다른 단어의 일부가 아닌지 확인
            int before = idx - 1;
            boolean boundary = before < 0
                    || cd.charAt(before) == ';' || cd.charAt(before) == ' ' || cd.charAt(before) == '\t';
            int afterName = idx + needle.length();
            if (boundary && afterName < cd.length() && cd.charAt(afterName) == '=') {
                return readValue(cd, afterName + 1);
            }
            idx = lower.indexOf(needle, idx + 1);
        }
        return null;
    }

    /** {@code filename*=값} 형태의 파라미터를 추출합니다. */
    private static String extParameter(String cd, String param) {
        String lower = cd.toLowerCase(Locale.ROOT);
        int idx = lower.indexOf(param.toLowerCase(Locale.ROOT));
        while (idx >= 0) {
            int before = idx - 1;
            boolean boundary = before < 0
                    || cd.charAt(before) == ';' || cd.charAt(before) == ' ' || cd.charAt(before) == '\t';
            int afterName = idx + param.length();
            if (boundary && afterName < cd.length() && cd.charAt(afterName) == '=') {
                return readValue(cd, afterName + 1);
            }
            idx = lower.indexOf(param.toLowerCase(Locale.ROOT), idx + 1);
        }
        return null;
    }

    /** {@code '='} 뒤의 값을 읽습니다. 따옴표로 시작하면 닫는 따옴표까지, 아니면 ';' 까지. */
    private static String readValue(String cd, int from) {
        if (from >= cd.length()) {
            return "";
        }
        int i = from;
        while (i < cd.length() && (cd.charAt(i) == ' ' || cd.charAt(i) == '\t')) {
            i++;
        }
        if (i >= cd.length()) {
            return "";
        }
        if (cd.charAt(i) == '"') {
            int close = cd.indexOf('"', i + 1);
            return close < 0 ? cd.substring(i + 1) : cd.substring(i + 1, close);
        }
        int semi = cd.indexOf(';', i);
        String v = semi < 0 ? cd.substring(i) : cd.substring(i, semi);
        return v.trim();
    }
}
