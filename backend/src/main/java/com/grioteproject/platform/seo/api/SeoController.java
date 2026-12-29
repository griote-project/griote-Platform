package com.grioteproject.platform.seo.api;

import com.grioteproject.platform.seo.application.SeoCatalog;
import com.grioteproject.platform.seo.application.SharePreviews;
import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.shared.exception.NotFoundException;

import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * What search engines, assistants and link previews read. The web server answers /robots.txt,
 * /sitemap.xml and /llms.txt from here, and gives a crawler this snapshot instead of the shell of
 * the application for the page of a thesis, an article or an announcement.
 */
@RestController
@RequestMapping("/api/seo")
class SeoController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic();

    private final SeoCatalog catalog;
    private final SharePreviews previews;
    private final SeoDocuments documents;

    SeoController(SeoCatalog catalog, SharePreviews previews, @Value("${app.site.url}") String siteUrl, ObjectMapper json) {
        this.catalog = catalog;
        this.previews = previews;
        this.documents = new SeoDocuments(siteUrl, json);
    }

    @GetMapping(value = "/robots", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    ResponseEntity<String> robots() {
        return ResponseEntity.ok().cacheControl(CACHE).body(documents.robots());
    }

    @GetMapping(value = "/sitemap", produces = MediaType.APPLICATION_XML_VALUE)
    ResponseEntity<String> sitemap() {
        return ResponseEntity.ok().cacheControl(CACHE).body(documents.sitemap(catalog.listPages()));
    }

    @GetMapping(value = "/llms", produces = "text/plain;charset=UTF-8")
    ResponseEntity<String> llms() {
        return ResponseEntity.ok().cacheControl(CACHE).body(documents.llms(catalog.listPages()));
    }

    @GetMapping(value = "/{segment}/{ref}", produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    ResponseEntity<String> snapshot(@PathVariable String segment, @PathVariable String ref) {
        SeoKind kind = SeoKind.ofSegment(segment).orElseThrow(() -> new NotFoundException("Page", "segment", segment));
        var page = catalog.findPage(kind, ref).orElseThrow(() -> new NotFoundException("Page", "adresse", ref));
        return ResponseEntity.ok().cacheControl(CACHE).body(documents.snapshot(page));
    }

    /** The picture shown under a shared link. Its address changes with the page, so it may be kept long. */
    @GetMapping(value = "/{segment}/{ref}/image", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> image(@PathVariable String segment, @PathVariable String ref) {
        byte[] picture = SeoKind.ofSegment(segment).flatMap(kind -> previews.findImage(kind, ref))
                .orElseThrow(() -> new NotFoundException("Image", "adresse", ref));
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic()).body(picture);
    }
}
