package kr.salzip.imjangwang.util;

/**
 * JSON 문자열 조립 유틸 (외부 JSON 라이브러리 없이 사용).
 *
 * <p>{@link #quote(String)} 는 JSON 문자열 리터럴을 만듭니다.
 * {@code < > &} 와 U+2028/U+2029 도 이스케이프하므로 결과를
 * {@code <script>} 안에 넣거나 innerHTML 로 다뤄도 안전합니다.</p>
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    /** 문자열 → JSON 문자열 리터럴("..." 포함). null 은 빈 문자열로 처리. */
    public static String quote(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '<':  sb.append("\\u003c"); break;
                case '>':  sb.append("\\u003e"); break;
                case '&':  sb.append("\\u0026"); break;
                case '\u2028': sb.append("\\u2028"); break;
                case '\u2029': sb.append("\\u2029"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }
}
