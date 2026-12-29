package com.grioteproject.platform.depot.domain.port;

import com.grioteproject.platform.depot.domain.model.PageSheet;

import java.io.InputStream;
import java.util.function.Supplier;

/** Turns a PDF into pictures of its pages. {@code key} names the file, so that one read lately is not fetched again. */
public interface PageRenderer {

    PageSheet measure(String key, Supplier<InputStream> source);

    /** The page, from 1, as a JPEG with {@code mark} written across it. */
    byte[] draw(String key, Supplier<InputStream> source, int page, String mark);
}
