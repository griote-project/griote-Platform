package com.grioteproject.platform.content.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.content.domain.model.Announcement;
import com.grioteproject.platform.content.domain.model.RichText;
import com.grioteproject.platform.content.domain.port.AnnouncementStore;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.CoverImages;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

public class AnnouncementServiceImpl implements AnnouncementService {
    private final AnnouncementStore announcements;
    private final StorageService storage;
    private final Clock clock;
    private final AnnouncementViews views;

    public AnnouncementServiceImpl(AnnouncementStore announcements, AccountDirectory accounts, StorageService storage,
                                   Clock clock) {
        this.announcements = announcements;
        this.storage = storage;
        this.clock = clock;
        this.views = new AnnouncementViews(accounts);
    }

    @Override
    public AnnouncementView create(Long authorId, AnnouncementDraft draft, Upload cover) {
        String title = title(draft.title());
        String content = content(draft.content());
        String coverImage = CoverImages.resolveOptional(storage, cover, null, null);
        try {
            return views.of(announcements.save(Announcement.builder().authorId(authorId).title(title).content(content)
                    .coverImage(coverImage).featured(draft.featured()).priority(draft.priority()).build()));
        } catch (RuntimeException failed) {
            CoverImages.discard(storage, coverImage);
            throw failed;
        }
    }

    @Override
    public AnnouncementView update(Long id, AnnouncementChanges changes, Upload cover) {
        Announcement announcement = required(id);
        if (changes.title() != null) announcement.setTitle(title(changes.title()));
        if (changes.content() != null) announcement.setContent(content(changes.content()));
        if (changes.featured() != null) announcement.setFeatured(changes.featured());
        if (changes.priority() != null) announcement.setPriority(changes.priority());
        String previous = announcement.getCoverImage();
        String coverImage = CoverImages.resolveOptional(storage, cover, null, previous);
        announcement.setCoverImage(coverImage);
        announcement.setUpdatedAt(Instant.now());
        try {
            announcements.save(announcement);
        } catch (RuntimeException failed) {
            if (coverImage != null && !coverImage.equals(previous)) CoverImages.discard(storage, coverImage);
            throw failed;
        }
        if (previous != null && !previous.equals(coverImage)) CoverImages.discard(storage, previous);
        return views.of(required(id));
    }

    @Override
    public AnnouncementView publish(Long id) {
        Announcement announcement = required(id);
        announcement.publish(clock.instant());
        return saved(announcement);
    }

    @Override
    public AnnouncementView archive(Long id) {
        Announcement announcement = required(id);
        announcement.archive(clock.instant());
        return saved(announcement);
    }

    @Override
    public AnnouncementView schedule(Long id, Instant at) {
        Announcement announcement = required(id);
        announcement.schedule(at, clock.instant());
        return saved(announcement);
    }

    @Override
    public AnnouncementView unschedule(Long id) {
        Announcement announcement = required(id);
        announcement.unschedule();
        return saved(announcement);
    }

    @Override
    public void delete(Long id) {
        Announcement announcement = required(id);
        announcements.delete(id);
        CoverImages.discard(storage, announcement.getCoverImage());
    }

    @Override
    public AnnouncementView requireVisible(Viewer viewer, Long id) {
        Announcement announcement = required(id);
        if (!announcement.isPublished() && !viewer.admin()) throw new NotFoundException("Annonce", "id", id);
        return views.of(announcement);
    }

    @Override
    public List<AnnouncementView> listPublished() {
        return views.ofAll(announcements.findPublished());
    }

    @Override
    public List<AnnouncementView> listAll() {
        return views.ofAll(announcements.findAll());
    }

    private AnnouncementView saved(Announcement announcement) {
        announcement.setUpdatedAt(Instant.now());
        return views.of(announcements.save(announcement));
    }

    private Announcement required(Long id) {
        return announcements.findById(id).orElseThrow(() -> new NotFoundException("Annonce", "id", id));
    }

    private static String title(String value) {
        if (value == null || value.isBlank()) throw new BadRequestException("Le titre est obligatoire.");
        String clean = value.strip();
        if (clean.length() > 255) throw new BadRequestException("Le titre ne doit pas dépasser 255 caractères.");
        return clean;
    }

    private static String content(String value) {
        String clean = RichText.clean(value);
        if (clean == null || clean.isBlank()) throw new BadRequestException("Le contenu est obligatoire.");
        return clean;
    }
}
