package com.grioteproject.platform.seo.application;

import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;
import com.grioteproject.platform.seo.domain.port.ShareImages;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class SharePreviewsImpl implements SharePreviews {

    /** A link sent to a group is asked for by every network at once: the last pictures are kept. */
    private static final int KEPT = 50;

    private final SeoCatalog catalog;
    private final ShareImages images;
    private final Map<SeoPage, byte[]> drawn = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<SeoPage, byte[]> eldest) {
            return size() > KEPT;
        }
    };

    public SharePreviewsImpl(SeoCatalog catalog, ShareImages images) {
        this.catalog = catalog;
        this.images = images;
    }

    @Override
    public Optional<byte[]> findImage(SeoKind kind, String ref) {
        return catalog.findPage(kind, ref).map(page -> {
            synchronized (drawn) {
                return drawn.computeIfAbsent(page, images::draw);
            }
        });
    }
}
