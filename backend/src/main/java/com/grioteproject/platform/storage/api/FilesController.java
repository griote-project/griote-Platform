package com.grioteproject.platform.storage.api;

import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.storage.domain.ImageFormat;
import com.grioteproject.platform.storage.domain.StorageService;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/**
 * Serves uploaded objects back to readers and to the SPA. Objects are identified by
 * their storage key; the caller never builds a direct MinIO URL.
 */
@RestController
@RequestMapping("/api/files")
public class FilesController {
    private final StorageService storage;

    public FilesController(StorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/{key}")
    public void download(@PathVariable String key, HttpServletResponse response) throws IOException {
        Optional<StorageService.StoredObject> stored = storage.read(key);
        if (stored.isEmpty()) throw new NotFoundException("Fichier", "clé", key);

        StorageService.StoredObject object = stored.get();
        // Anything but a plain picture is handed over as a download: an HTML or SVG file stored
        // before the checks existed would otherwise run its scripts from this address.
        boolean picture = ImageFormat.isPicture(object.contentType());
        response.setContentType(picture ? object.contentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setContentLengthLong(object.size());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "default-src 'none'; sandbox");
        if (!picture) response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment");
        // The key is random and its content never changes: browsers and proxies may keep it for good.
        response.setHeader(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable");
        try (InputStream in = object.content(); var out = response.getOutputStream()) {
            in.transferTo(out);
        }
    }
}
