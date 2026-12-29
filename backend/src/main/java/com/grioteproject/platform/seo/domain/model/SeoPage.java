package com.grioteproject.platform.seo.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * What a crawler needs to know about one public page. Only published content becomes one; the
 * image is a path or an address as stored, made absolute where the page is written.
 */
public record SeoPage(SeoKind kind, Long id, String title, String description, String imagePath, Instant published,
                      Instant modified, String author, String section, List<String> keywords, String institution,
                      boolean research, String slug, Integer year) {

    /** Where the web server answers with the pictures drawn from a page. */
    public static final String DRAWN = "/apercu/";

    public SeoPage {
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
    }

    /** A page addressed by its id, that is not a research publication. */
    public SeoPage(SeoKind kind, Long id, String title, String description, String imagePath, Instant published,
                   Instant modified, String author, String section, List<String> keywords, String institution) {
        this(kind, id, title, description, imagePath, published, modified, author, section, keywords, institution, false, null, null);
    }

    /** The words of the title when there are some, the id otherwise; a slug of digits alone would be read as an id. */
    public String path() {
        boolean readable = slug != null && !slug.isBlank() && !slug.chars().allMatch(Character::isDigit);
        return "/" + kind.segment() + "/" + (readable ? slug : id);
    }

    /** Whether an address names this page, by its id or its slug. */
    public boolean isNamed(String ref) {
        return String.valueOf(id).equals(ref) || (slug != null && slug.equals(ref));
    }
}
