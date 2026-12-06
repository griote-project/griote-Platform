package com.grioteproject.platform.content.application;

import com.grioteproject.platform.content.domain.model.AnnouncementStatus;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.Viewer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnnouncementServiceTest {

    private final ContentFixture f = new ContentFixture();

    private AnnouncementView draft(String title) {
        return f.announcementService.create(f.admin.getId(), new AnnouncementDraft(title, "Le message", false, 0), null);
    }

    @Test
    @DisplayName("an announcement starts as a draft written by the admin, with its flags and cover")
    void creates() {
        AnnouncementView view = f.announcementService.create(f.admin.getId(),
                new AnnouncementDraft(" Assemblée ", "Rendez-vous samedi", true, 5), ContentFixture.image("a.png"));

        assertThat(view.announcement().getStatus()).isEqualTo(AnnouncementStatus.DRAFT);
        assertThat(view.announcement().getTitle()).isEqualTo("Assemblée");
        assertThat(view.announcement().isFeatured()).isTrue();
        assertThat(view.announcement().getPriority()).isEqualTo(5);
        assertThat(view.announcement().getCoverImage()).startsWith("/api/files/");
        assertThat(view.author().id()).isEqualTo(f.admin.getId());
        assertThat(f.storage.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("what could run in a reader's browser is removed from an update as well as from a creation")
    void cleansTheContent() {
        AnnouncementView created = f.announcementService.create(f.admin.getId(),
                new AnnouncementDraft("Titre", "<p>Message</p><iframe src=\"https://evil.example\"></iframe>", false, 0), null);
        assertThat(created.announcement().getContent()).isEqualTo("<p>Message</p>");

        AnnouncementView updated = f.announcementService.update(created.announcement().getId(),
                new AnnouncementChanges(null, "<a href=\"javascript:alert(1)\">ici</a>", null, null), null);
        assertThat(updated.announcement().getContent()).doesNotContain("javascript").contains("ici");
    }

    @Test
    @DisplayName("a title and a content are required")
    void requiresTitleAndContent() {
        assertThatThrownBy(() -> f.announcementService.create(f.admin.getId(), new AnnouncementDraft(" ", "x", false, 0), null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.announcementService.create(f.admin.getId(), new AnnouncementDraft("T", null, false, 0), null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("an update changes only what is given and swaps the cover in storage")
    void updates() {
        AnnouncementView created = f.announcementService.create(f.admin.getId(),
                new AnnouncementDraft("Titre", "Message", false, 1), ContentFixture.image("a.png"));
        Long id = created.announcement().getId();

        AnnouncementView updated = f.announcementService.update(id,
                new AnnouncementChanges(null, "Autre message", true, null), ContentFixture.image("b.png"));

        assertThat(updated.announcement().getTitle()).isEqualTo("Titre");
        assertThat(updated.announcement().getContent()).isEqualTo("Autre message");
        assertThat(updated.announcement().isFeatured()).isTrue();
        assertThat(updated.announcement().getPriority()).isEqualTo(1);
        assertThat(updated.announcement().getCoverImage()).isNotEqualTo(created.announcement().getCoverImage());
        assertThat(f.storage.count()).isEqualTo(1);
        assertThatThrownBy(() -> f.announcementService.update(99L, new AnnouncementChanges(null, null, null, null), null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("publishing dates the announcement, a second publish is refused, archiving dates it too")
    void lifecycle() {
        Long id = draft("Titre").announcement().getId();

        AnnouncementView published = f.announcementService.publish(id);
        assertThat(published.announcement().getStatus()).isEqualTo(AnnouncementStatus.PUBLISHED);
        assertThat(published.announcement().getPublishedAt()).isEqualTo(f.clock.instant());
        assertThatThrownBy(() -> f.announcementService.publish(id)).isInstanceOf(BadRequestException.class);

        AnnouncementView archived = f.announcementService.archive(id);
        assertThat(archived.announcement().getStatus()).isEqualTo(AnnouncementStatus.ARCHIVED);
        assertThat(archived.announcement().getArchivedAt()).isEqualTo(f.clock.instant());

        AnnouncementView again = f.announcementService.publish(id);
        assertThat(again.announcement().getStatus()).isEqualTo(AnnouncementStatus.PUBLISHED);
        assertThat(again.announcement().getArchivedAt()).isNull();
    }

    @Test
    @DisplayName("visitors see published announcements only; an admin sees every one")
    void visibility() {
        Long hidden = draft("Brouillon").announcement().getId();
        Long shown = draft("En ligne").announcement().getId();
        f.announcementService.publish(shown);

        assertThat(f.announcementService.listPublished()).extracting(v -> v.announcement().getId()).containsExactly(shown);
        assertThat(f.announcementService.listAll()).hasSize(2);
        assertThatThrownBy(() -> f.announcementService.requireVisible(Viewer.anonymous(), hidden)).isInstanceOf(NotFoundException.class);
        assertThat(f.announcementService.requireVisible(Viewer.anonymous(), shown).announcement().getId()).isEqualTo(shown);
        assertThat(f.announcementService.requireVisible(f.viewer(f.admin), hidden).announcement().getId()).isEqualTo(hidden);
    }

    @Test
    @DisplayName("deleting an announcement removes it and its cover")
    void deletes() {
        Long id = f.announcementService.create(f.admin.getId(), new AnnouncementDraft("Titre", "Message", false, 0),
                ContentFixture.image("a.png")).announcement().getId();

        f.announcementService.delete(id);

        assertThat(f.announcements.contains(id)).isFalse();
        assertThat(f.storage.count()).isZero();
        assertThatThrownBy(() -> f.announcementService.delete(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("scheduling stores the date and keeps the announcement hidden; unscheduling removes it")
    void schedule() {
        Long id = draft("Titre").announcement().getId();
        Instant later = f.clock.instant().plusSeconds(3600);

        f.announcementService.schedule(id, later);

        assertThat(f.announcements.stored(id).getScheduledAt()).isEqualTo(later);
        assertThat(f.announcementService.listPublished()).isEmpty();
        assertThatThrownBy(() -> f.announcementService.schedule(id, f.clock.instant())).isInstanceOf(BadRequestException.class);
        f.announcementService.unschedule(id);
        assertThat(f.announcements.stored(id).getScheduledAt()).isNull();
        assertThatThrownBy(() -> f.announcementService.schedule(99L, later)).isInstanceOf(NotFoundException.class);
    }
}
