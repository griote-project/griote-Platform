package com.grioteproject.platform.seo.domain.port;

import com.grioteproject.platform.seo.domain.model.SeoPage;

/** Draws the picture messaging apps and social networks show under a shared link. */
public interface ShareImages {

    /** A JPEG of 1200 by 630, the size every network accepts. */
    byte[] draw(SeoPage page);
}
