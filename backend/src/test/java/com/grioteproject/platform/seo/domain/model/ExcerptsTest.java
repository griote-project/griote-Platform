package com.grioteproject.platform.seo.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExcerptsTest {

    @Test
    @DisplayName("markup and extra spaces are removed")
    void stripsMarkup() {
        assertThat(Excerpts.of("<p>Un   <strong>mémoire</strong>&nbsp;sur l'IA &amp; les données</p>", 200))
                .isEqualTo("Un mémoire sur l'IA & les données");
    }

    @Test
    @DisplayName("a long text is cut on a word with an ellipsis, a short one is left alone")
    void cutsOnAWord() {
        String cut = Excerpts.of("alpha bravo charlie delta echo foxtrot", 20);

        assertThat(cut).isEqualTo("alpha bravo charlie…");
        assertThat(cut.length()).isLessThanOrEqualTo(20);
        assertThat(Excerpts.of("court", 20)).isEqualTo("court");
    }

    @Test
    @DisplayName("nothing in, nothing out")
    void empty() {
        assertThat(Excerpts.of(null, 20)).isEmpty();
    }
}
