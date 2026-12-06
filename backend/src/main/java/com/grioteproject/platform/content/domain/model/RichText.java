package com.grioteproject.platform.content.domain.model;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/**
 * The formatting an editor may put in an article or an announcement. Anything else is removed
 * before it is stored: the text is shown to every visitor as HTML, so a script slipped into it
 * would run in their browser.
 */
public final class RichText {

    private static final Safelist ALLOWED = Safelist.none()
            .addTags("p", "br", "hr", "h1", "h2", "h3", "h4", "strong", "b", "em", "i", "u", "s", "code", "pre",
                    "blockquote", "ul", "ol", "li", "a")
            .addAttributes("a", "href", "target")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer nofollow");

    private static final Document.OutputSettings COMPACT = new Document.OutputSettings().prettyPrint(false);

    private RichText() {
    }

    /** The same text with only the allowed formatting; null stays null. */
    public static String clean(String html) {
        return html == null ? null : Jsoup.clean(html, "", ALLOWED, COMPACT);
    }
}
