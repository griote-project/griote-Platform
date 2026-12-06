package com.grioteproject.platform.site.application;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;
import com.grioteproject.platform.site.domain.model.MediaImage;
import com.grioteproject.platform.site.domain.port.MediaImageStore;
import com.grioteproject.platform.site.domain.port.SiteEntryStore;
import com.grioteproject.platform.storage.domain.ImageFormat;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.StoredFiles;
import com.grioteproject.platform.storage.domain.Upload;

import java.time.Clock;

public class MediaLibraryServiceImpl implements MediaLibraryService {

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final String PUBLIC_PREFIX = "/api/files/";

    private final MediaImageStore images;
    private final SiteEntryStore entries;
    private final StorageService storage;
    private final Clock clock;

    public MediaLibraryServiceImpl(MediaImageStore images, SiteEntryStore entries, StorageService storage, Clock clock) {
        this.images = images;
        this.entries = entries;
        this.storage = storage;
        this.clock = clock;
    }

    @Override
    public Paged<MediaImage> list(String search, PageQuery page) {
        return images.findPage(search == null || search.isBlank() ? null : search.strip(), page);
    }

    @Override
    public MediaImage upload(Upload upload, String name, Long adminId) {
        if (upload == null || upload.isEmpty()) throw new BadRequestException("Choisissez une image.");
        if (upload.content().length > MAX_BYTES) throw new BadRequestException("L'image ne doit pas dépasser 8 Mo.");
        ImageFormat format = ImageFormat.detect(upload.content())
                .orElseThrow(() -> new BadRequestException("Formats acceptés : JPG, PNG, WebP ou GIF."));
        // The stored name takes its extension from what the file is, never from what it is called.
        String key = storage.store("image" + format.extension(), upload.content(), format.contentType());
        return images.save(new MediaImage(null, StoredFiles.publicPath(key), nameOf(name, upload.originalName()),
                format.contentType(), upload.content().length, adminId, clock.instant()));
    }

    @Override
    public MediaImage rename(Long id, String name) {
        return images.save(required(id).renamed(name));
    }

    @Override
    public void delete(Long id) {
        MediaImage image = required(id);
        if (entries.mentions(image.url())) {
            throw new ConflictException("Cette image est affichée sur le site : remplacez-la avant de la supprimer.");
        }
        images.delete(id);
        if (image.url().startsWith(PUBLIC_PREFIX)) storage.delete(image.url().substring(PUBLIC_PREFIX.length()));
    }

    private MediaImage required(Long id) {
        return images.findById(id).orElseThrow(() -> new NotFoundException("Image", "id", id));
    }

    private static String nameOf(String given, String fileName) {
        if (given != null && !given.isBlank()) return given;
        if (fileName == null) return "Image";
        String base = fileName.replaceFirst("\\.[^.]*$", "").strip();
        return base.isEmpty() ? "Image" : base;
    }
}
