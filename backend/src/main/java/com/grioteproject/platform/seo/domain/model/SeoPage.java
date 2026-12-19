package com.grioteproject.platform.seo.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * What a crawler needs to know about one public page. Only published content becomes one; the
 * image is a path or an address as stored, made absolute where the page is written.
 */
public record SeoPage(SeoKind kind, Long id, String title, String description, String imagePath, Instant published,
                      Instant modified, String author, String section, List<String> keywords, String institution) {

    public SeoPage {
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
    }

    public String path() {
        return "/" + kind.segment() + "/" + id;
    }
}
