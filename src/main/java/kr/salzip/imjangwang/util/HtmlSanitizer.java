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

    private HtmlSanitizer() {
    }

    /** 본문 살균. null/빈 문자열은 그대로 반환. */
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

    /** 순수 텍스트만 (요약 생성용). */
    public static String toText(String html) {
        return html == null ? "" : Jsoup.parse(html).text();
    }
}
