package com.grioteproject.platform.seo.application;

import com.grioteproject.platform.seo.domain.model.SeoKind;

import java.util.Optional;

/** The picture of a shared link. */
public interface SharePreviews {

    /** The JPEG of a published page, or nothing. */
    Optional<byte[]> findImage(SeoKind kind, String ref);
}
