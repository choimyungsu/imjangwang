package kr.salzip.imjangwang.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

/**
 * 관리자 본문 HTML 살균 (XSS 방어).
 *
 * <p>허용 태그만 남기고 script/iframe/on* 속성/javascript: URL 을 제거합니다.
 * YouTube 임베드는 iframe 대신 링크 테이블(iw_content_link)로 처리하므로
 * 본문에서는 iframe 을 허용하지 않습니다.</p>
 *
 * <p>{@link #clean(String)} 은 기사형 본문용(태그 위주, style/class 제거),
 * {@link #cleanDoc(String)} 은 <b>자료 메뉴</b>용 — 관리자가 올린 HTML 문서의
 * 디자인을 유지하기 위해 {@code <style>} · {@code class} · {@code id} · 인라인
 * {@code style} 속성을 허용하되, CSS 안의 javascript:/expression()/@import 와
 * script·on* 속성은 제거합니다.</p>
 */
public final class HtmlSanitizer {

    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("figure", "figcaption", "mark", "del", "ins", "hr", "s")
            .addAttributes("a", "href", "title", "target", "rel")
            .addAttributes("img", "src", "alt", "title", "width", "height", "loading")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan", "scope")
            .addAttributes("blockquote", "cite")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addProtocols("img", "src", "http", "https")
            .preserveRelativeLinks(true);

    /** 자료(문서형 HTML)용 — class/id/style 속성과 style 태그를 허용. */
    private static final Safelist DOC_SAFELIST = Safelist.relaxed()
            .addTags("figure", "figcaption", "mark", "del", "ins", "hr", "s",
                    "section", "article", "header", "footer", "main", "aside", "nav",
                    "dl", "dt", "dd", "col", "colgroup", "caption")
            .addAttributes(":all", "class", "id", "style", "title")
            .addAttributes("a", "href", "target", "rel")
            .addAttributes("img", "src", "alt", "width", "height", "loading")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan", "scope")
            .addAttributes("col", "span", "width")
            .addAttributes("blockquote", "cite")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addProtocols("img", "src", "http", "https")
            .preserveRelativeLinks(true);

    private static final String[] DROP_SELECTORS = {
            "script", "iframe", "object", "embed", "applet", "link", "meta", "base",
            "form", "input", "button", "textarea", "select", "frame", "frameset"
    };

    private HtmlSanitizer() {
    }

    /** 기사형 본문 살균. null/빈 문자열은 그대로 반환. */
    public static String clean(String html) {
        if (html == null || html.trim().isEmpty()) {
            return html;
        }
        Document.OutputSettings settings = new Document.OutputSettings().prettyPrint(false);
        String cleaned = Jsoup.clean(html, "", SAFELIST, settings);
        // 외부 링크는 새 창 + noopener
        org.jsoup.nodes.Document doc = Jsoup.parseBodyFragment(cleaned);
        for (Element a : doc.select("a[href]")) {
            String href = a.attr("href");
            if (href.startsWith("http://") || href.startsWith("https://")) {
                a.attr("target", "_blank");
                a.attr("rel", "noopener noreferrer nofollow");
            }
        }
        for (Element img : doc.select("img")) {
            img.attr("loading", "lazy");
        }
        doc.outputSettings(settings);
        return doc.body().html();
    }

    /**
     * 자료 메뉴용 — 문서형 HTML 살균.
     *
     * <p>업로드한 HTML 문서 전체(또는 본문 조각)를 받아 <b>하나의 완결된 HTML 문서</b>로
     * 정리해 돌려줍니다. 문서의 {@code <style>} 내용은 안전하게 다듬어 head 에 그대로
     * 남기므로, 공개 화면에서 원래 디자인(Typography·카드·색상)이 유지됩니다.</p>
     */
    public static String cleanDoc(String html) {
        if (html == null || html.trim().isEmpty()) {
            return html;
        }
        Document src = Jsoup.parse(html);

        // 위험 요소 제거(스타일은 먼저 따로 뽑아 둔다)
        StringBuilder css = new StringBuilder();
        for (Element st : src.select("style")) {
            String c = sanitizeCss(st.data());
            if (!c.trim().isEmpty()) {
                css.append(c).append('\n');
            }
            st.remove();
        }
        String title = "";
        Element t = src.selectFirst("title");
        if (t != null) {
            title = t.text().trim();
            t.remove();
        }
        for (String sel : DROP_SELECTORS) {
            src.select(sel).remove();
        }

        Document.OutputSettings settings = new Document.OutputSettings().prettyPrint(false);
        String bodyHtml = Jsoup.clean(src.body().html(), "", DOC_SAFELIST, settings);

        Document doc = Jsoup.parseBodyFragment(bodyHtml);
        doc.outputSettings(settings);
        for (Element a : doc.select("a[href]")) {
            String href = a.attr("href");
            if (href.startsWith("http://") || href.startsWith("https://")) {
                a.attr("target", "_blank");
                a.attr("rel", "noopener noreferrer nofollow");
            }
        }
        for (Element img : doc.select("img")) {
            img.attr("loading", "lazy");
        }
        for (Element el : doc.select("[style]")) {
            String s = sanitizeCss(el.attr("style"));
            if (s.trim().isEmpty()) {
                el.removeAttr("style");
            } else {
                el.attr("style", s);
            }
        }

        StringBuilder out = new StringBuilder();
        out.append("<!DOCTYPE html>\n<html lang=\"ko\">\n<head>\n<meta charset=\"utf-8\">\n");
        out.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n");
        if (!title.isEmpty()) {
            out.append("<title>").append(WebUtil.esc(title)).append("</title>\n");
        }
        if (css.length() > 0) {
            out.append("<style>\n").append(css).append("</style>\n");
        }
        out.append("</head>\n<body>\n").append(doc.body().html()).append("\n</body>\n</html>");
        return out.toString();
    }

    /** CSS 안의 스크립트 실행 구문(expression(), javascript:, @import 등)을 제거. */
    public static String sanitizeCss(String css) {
        if (css == null) {
            return "";
        }
        String c = css.replace("</style", "<\\/style");
        c = c.replaceAll("(?i)javascript\\s*:", "");
        c = c.replaceAll("(?i)vbscript\\s*:", "");
        c = c.replaceAll("(?i)expression\\s*\\(", "(");
        c = c.replaceAll("(?i)@import[^;\\n]*(;|\\n|$)", " ");
        c = c.replaceAll("(?i)behavior\\s*:", "x-behavior:");
        c = c.replaceAll("(?i)-moz-binding\\s*:", "x-moz-binding:");
        c = c.replaceAll("(?i)url\\s*\\(\\s*['\"]?\\s*(javascript|vbscript)", "url(");
        return c;
    }


    /** 문서형 HTML 에서 순수 텍스트만 추출(style/script 제외, 요약 생성용). */
    public static String docText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        Document d = Jsoup.parse(html);
        d.select("style, script").remove();
        return d.body() == null ? "" : d.body().text();
    }

    /** 순수 텍스트만 (요약 생성용). */
    public static String toText(String html) {
        return html == null ? "" : Jsoup.parse(html).text();
    }
}
