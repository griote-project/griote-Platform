package com.grioteproject.platform.seo.application;

import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;

import java.util.List;
import java.util.Optional;

public interface SeoCatalog {

    /** Every published thesis, article and announcement, the most recently changed first. */
    List<SeoPage> listPages();

    /** A published page, or nothing: a draft, a rejected work or an unknown id or slug looks the same. */
    Optional<SeoPage> findPage(SeoKind kind, String ref);
}
