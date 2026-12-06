package com.grioteproject.platform.content.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextTest {

    @Test
    @DisplayName("the formatting an editor offers goes through untouched")
    void keepsTheFormatting() {
        String html = "<h2>Titre</h2><p>Un <strong>mot</strong>, un <em>autre</em> et <u>un dernier</u>.</p>"
                + "<ul><li>un</li><li>deux</li></ul><blockquote>Cité</blockquote>";

        assertThat(RichText.clean(html)).isEqualTo(html);
    }

    @Test
    @DisplayName("scripts, event handlers, frames and styles are removed")
    void removesWhatRuns() {
        String cleaned = RichText.clean("<p onclick=\"steal()\">Texte</p><script>alert(1)</script>"
                + "<img src=x onerror=alert(2)><iframe src=\"https://evil.example\"></iframe>"
                + "<style>body{display:none}</style><svg onload=alert(3)></svg>");

        assertThat(cleaned).isEqualTo("<p>Texte</p>");
    }

    @Test
    @DisplayName("a link keeps an http, https or mailto address and always opens safely; javascript: is dropped")
    void cleansLinks() {
        assertThat(RichText.clean("<a href=\"https://griote.org\" target=\"_blank\">site</a>"))
                .isEqualTo("<a href=\"https://griote.org\" target=\"_blank\" rel=\"noopener noreferrer nofollow\">site</a>");
        assertThat(RichText.clean("<a href=\"mailto:contact@griote.org\">écrire</a>")).contains("mailto:contact@griote.org");
        assertThat(RichText.clean("<a href=\"javascript:alert(1)\">clic</a>")).doesNotContain("javascript").contains("clic");
        assertThat(RichText.clean("<a href=\"data:text/html;base64,PHNjcmlwdD4=\">clic</a>")).doesNotContain("data:");
    }

    @Test
    @DisplayName("nothing in, nothing out")
    void nullStaysNull() {
        assertThat(RichText.clean(null)).isNull();
        assertThat(RichText.clean("<script>x</script>")).isEmpty();
    }
}
