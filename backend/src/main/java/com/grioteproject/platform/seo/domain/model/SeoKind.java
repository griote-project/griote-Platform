package com.grioteproject.platform.seo.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** The kinds of public page that have a page of their own, with the first segment of their address. */
public enum SeoKind {
    DEPOT("depots"),
    ARTICLE("articles"),
    ANNOUNCEMENT("annonces");

    private final String segment;

    SeoKind(String segment) {
        this.segment = segment;
    }

    public String segment() {
        return segment;
    }

    public static Optional<SeoKind> ofSegment(String segment) {
        return Arrays.stream(values()).filter(kind -> kind.segment.equals(segment)).findFirst();
    }
}
