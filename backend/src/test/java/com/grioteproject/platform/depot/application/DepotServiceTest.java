package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.support.Pictures;
import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DepotServiceTest {

    private final DepotFixture f = new DepotFixture();

    @Test
    @DisplayName("a depot is created as a draft owned by the member, with a slug, its tags and its documents stored")
    void createsADraft() {
        Long category = f.category("Histoire");
        Long tag = f.tag("Afrique");

        DepotView view = f.service.create(f.owner.getId(),
                new DepotDraft(" Mon dépôt ", "desc", category, List.of(tag, tag), null, null), null,
                List.of(DepotFixture.pdf("a.pdf"), DepotFixture.pdf("b.pdf")));

        assertThat(view.depot().getOwnerId()).isEqualTo(f.owner.getId());
        assertThat(view.depot().getTitle()).isEqualTo("Mon dépôt");
        assertThat(view.depot().getSlug()).isEqualTo("mon-depot");
        assertThat(view.depot().getReview().status()).isEqualTo(ReviewStatus.DRAFT);
        assertThat(view.category().getName()).isEqualTo("Histoire");
        assertThat(view.tags()).extracting("name").containsExactly("Afrique");
        assertThat(view.depot().getDocuments()).hasSize(2);
        assertThat(f.documentStorage.count()).isEqualTo(2);
        assertThat(f.events.uploaded).hasSize(2);
    }

    @Test
    @DisplayName("the academic details given at creation are stored, and an update changes only the fields it gives")
    void academicDetails() {
        AcademicDetails details = new AcademicDetails(AcademicLevel.MASTER, InstitutionType.PUBLIC, "Université de Douala",
                "Droit", 2023, "Français", null);

        DepotView created = f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, details, null), null, null);
        assertThat(f.depots.stored(created.depot().getId()).getDetails()).isEqualTo(details);

        DepotView updated = f.service.update(f.viewer(f.owner), created.depot().getId(), new DepotChanges(null, null, null, null,
                new AcademicDetails(null, null, null, "Droit privé", null, null, "Pr. Essomba")), null, null);

        assertThat(updated.depot().getDetails().discipline()).isEqualTo("Droit privé");
        assertThat(updated.depot().getDetails().supervisor()).isEqualTo("Pr. Essomba");
        assertThat(updated.depot().getDetails().institution()).isEqualTo("Université de Douala");
        assertThat(f.depots.stored(created.depot().getId()).getDetails().level()).isEqualTo(AcademicLevel.MASTER);
    }

    @Test
    @DisplayName("a depot comes with the name of its owner, alone or in a list")
    void namesTheOwner() {
        f.draft(f.owner, "Premier");
        f.draft(f.other, "Second");

        assertThat(f.service.list(f.viewer(f.admin), new DepotFilter(null, null, null, null)))
                .extracting(view -> view.owner().id()).containsExactlyInAnyOrder(f.owner.getId(), f.other.getId());
    }

    @Test
    @DisplayName("two depots with the same title get different slugs")
    void slugsAreUnique() {
        f.draft(f.owner, "Même titre");

        assertThat(f.draft(f.other, "Même titre").depot().getSlug()).isEqualTo("meme-titre-2");
    }

    @Test
    @DisplayName("a depot always starts as a draft: proofs can only be added to a depot that exists, and nobody publishes their own")
    void startingStatus() {
        DepotView draft = f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, ReviewStatus.DRAFT), null, null);
        assertThat(draft.depot().getReview().status()).isEqualTo(ReviewStatus.DRAFT);

        for (ReviewStatus refused : List.of(ReviewStatus.PENDING, ReviewStatus.PUBLISHED)) {
            assertThatThrownBy(() -> f.service.create(f.owner.getId(),
                    new DepotDraft("T", "desc", null, null, DepotFixture.details(), refused), null, List.of(DepotFixture.pdf("t.pdf"))))
                    .isInstanceOf(BadRequestException.class).hasMessageContaining("brouillon");
        }
        assertThat(f.documentStorage.count()).isZero();
    }

    @Test
    @DisplayName("a missing title, an unknown category or tag, or a forbidden file type creates and stores nothing")
    void refusesBadInput() {
        assertThatThrownBy(() -> f.service.create(f.owner.getId(), new DepotDraft(" ", null, null, null, null, null), null, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.owner.getId(), new DepotDraft("T", null, 99L, null, null, null), null, null))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.service.create(f.owner.getId(), new DepotDraft("T", null, null, List.of(99L), null, null), null, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, null), null,
                List.of(new Upload("a.exe", "application/x-msdownload", new byte[]{1}))))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("format PDF");

        assertThat(f.documentStorage.count()).isZero();
        assertThat(f.service.list(f.viewer(f.admin), DepotFilter.none())).isEmpty();
    }

    @Test
    @DisplayName("the list can be narrowed by level")
    void listsByLevel() {
        Long master = f.published(f.owner, "Mémoire").depot().getId();

        assertThat(ids(f.service.list(f.viewer(f.other), new DepotFilter(null, null, null, AcademicLevel.MASTER)))).containsExactly(master);
    }

    @Test
    @DisplayName("an author who changes a published thesis gets a draft back that stays editable until it is sent, and cannot change one under review or archived")
    void editingFollowsTheReviewState() {
        Long id = f.published(f.owner, "Publié").depot().getId();

        DepotView edited = f.service.update(f.viewer(f.owner), id, new DepotChanges("Titre corrigé", null, null, null, null), null, null);

        assertThat(edited.depot().getReview().status()).isEqualTo(ReviewStatus.DRAFT);
        // The form saves at each step: the second save used to be refused.
        f.service.update(f.viewer(f.owner), id, new DepotChanges(null, "Résumé corrigé", null, null, null), null, List.of());
        assertThat(f.depots.stored(id).getDescription()).isEqualTo("Résumé corrigé");
        f.review.submit(f.owner.getId(), id, true);
        assertThat(f.depots.stored(id).getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThatThrownBy(() -> f.service.update(f.viewer(f.owner), id, new DepotChanges("Encore", null, null, null, null), null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("vérification");

        Long archived = f.published(f.owner, "Archivé").depot().getId();
        f.review.archive(archived);
        assertThatThrownBy(() -> f.service.update(f.viewer(f.owner), archived, new DepotChanges("Non", null, null, null, null), null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("archivé");
    }

    @Test
    @DisplayName("an admin corrects a published thesis without taking it offline")
    void anAdminCorrectsInPlace() {
        Long id = f.published(f.owner, "Publié").depot().getId();

        DepotView edited = f.service.update(f.viewer(f.admin), id, new DepotChanges("Coquille corrigée", null, null, null, null), null, null);

        assertThat(edited.depot().getTitle()).isEqualTo("Coquille corrigée");
        assertThat(edited.depot().getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);
    }

    @Test
    @DisplayName("a preview image replaces the previous one in storage, and only an image is accepted")
    void coverImage() {
        DepotView created = f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, null),
                new Upload("c.png", "image/png", Pictures.png(1)), null);
        String first = created.depot().getCoverImage();
        assertThat(first).startsWith("/api/files/");

        DepotView updated = f.service.update(f.viewer(f.owner), created.depot().getId(),
                new DepotChanges(null, null, null, null, null), new Upload("d.png", "image/png", Pictures.png(2)), null);

        assertThat(updated.depot().getCoverImage()).isNotEqualTo(first);
        assertThat(f.storage.count()).isEqualTo(1);
        assertThatThrownBy(() -> f.service.update(f.viewer(f.owner), created.depot().getId(),
                new DepotChanges(null, null, null, null, null), new Upload("x.pdf", "application/pdf", new byte[]{1}), null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("only the owner or an admin may edit a depot; an update changes only what it names and adds documents")
    void updates() {
        DepotView created = f.draft(f.owner, "Titre");
        Long id = created.depot().getId();
        Long tag = f.tag("Culture");

        assertThatThrownBy(() -> f.service.update(f.viewer(f.other), id, new DepotChanges("Piraté", null, null, null, null), null, null))
                .isInstanceOf(NotFoundException.class);

        DepotView updated = f.service.update(f.viewer(f.owner), id, new DepotChanges("Nouveau titre", null, null, List.of(tag), null),
                null, List.of(DepotFixture.pdf("n.pdf")));

        assertThat(updated.depot().getTitle()).isEqualTo("Nouveau titre");
        assertThat(updated.depot().getDescription()).isEqualTo("desc");
        assertThat(updated.depot().getSlug()).isEqualTo("titre");
        assertThat(updated.tags()).extracting("name").containsExactly("Culture");
        assertThat(updated.depot().getDocuments()).hasSize(1);
        assertThat(f.service.update(f.viewer(f.admin), id, new DepotChanges("Par l'admin", null, null, null, null), null, null)
                .depot().getTitle()).isEqualTo("Par l'admin");
    }

    @Test
    @DisplayName("another member who can see a published depot still cannot change it")
    void visibleButNotEditable() {
        Long id = f.published(f.owner, "Public").depot().getId();

        assertThatThrownBy(() -> f.service.update(f.viewer(f.other), id, new DepotChanges("Piraté", null, null, null, null), null, null))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.service.delete(f.viewer(f.other), id)).isInstanceOf(ForbiddenException.class);
        assertThat(f.depots.stored(id).getTitle()).isEqualTo("Public");
    }

    @Test
    @DisplayName("deleting a depot removes it and every file it held")
    void deletes() {
        DepotView created = f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, null),
                new Upload("c.png", "image/png", Pictures.png(1)), List.of(DepotFixture.pdf("a.pdf")));
        assertThat(f.storage.count()).isEqualTo(1);
        assertThat(f.documentStorage.count()).isEqualTo(1);

        f.service.delete(f.viewer(f.owner), created.depot().getId());

        assertThat(f.depots.contains(created.depot().getId())).isFalse();
        assertThat(f.storage.count()).isZero();
        assertThat(f.documentStorage.count()).isZero();
    }

    @Test
    @DisplayName("an unpublished depot is invisible to everyone but its owner and admins")
    void visibility() {
        Long id = f.draft(f.owner, "Brouillon").depot().getId();

        assertThat(f.service.read(f.viewer(f.owner), id).depot().getId()).isEqualTo(id);
        assertThat(f.service.read(f.viewer(f.admin), id).depot().getId()).isEqualTo(id);
        assertThatThrownBy(() -> f.service.read(f.viewer(f.other), id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.service.read(Viewer.anonymous(), id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("opening a published depot counts a view for others, not for its owner, and tells analytics")
    void countsViews() {
        Long id = f.published(f.owner, "Public").depot().getId();

        assertThat(f.service.read(f.viewer(f.owner), id).depot().getViewCount()).isZero();
        assertThat(f.service.read(f.viewer(f.other), id).depot().getViewCount()).isEqualTo(1);
        f.service.read(Viewer.anonymous(), id);

        assertThat(f.depots.views(id)).isEqualTo(2);
        assertThat(f.events.viewed).hasSize(2);
        assertThat(f.events.viewed.get(0).viewerId()).isEqualTo(f.other.getId());
        assertThat(f.events.viewed.get(1).viewerId()).isNull();
    }

    @Test
    @DisplayName("the list shows visitors what is published, members also their own, admins everything, and filters")
    void lists() {
        Long ownerDraft = f.draft(f.owner, "Brouillon de A").depot().getId();
        Long otherDraft = f.draft(f.other, "Brouillon de B").depot().getId();
        Long published = f.published(f.other, "Publié de B").depot().getId();

        assertThat(ids(f.service.list(Viewer.anonymous(), DepotFilter.none()))).containsExactly(published);
        assertThat(ids(f.service.list(f.viewer(f.owner), DepotFilter.none()))).containsExactly(published, ownerDraft);
        assertThat(ids(f.service.list(f.viewer(f.admin), DepotFilter.none()))).containsExactly(published, otherDraft, ownerDraft);
        assertThat(ids(f.service.list(f.viewer(f.owner), new DepotFilter(ReviewStatus.DRAFT, null, null, null)))).containsExactly(ownerDraft);
        assertThat(ids(f.service.list(f.viewer(f.owner), new DepotFilter(null, f.other.getId(), null, null)))).containsExactly(published);
    }

    @Test
    @DisplayName("an account going away takes its depots' files with it")
    void discardsFiles() {
        f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, null),
                new Upload("c.png", "image/png", Pictures.png(1)), List.of(DepotFixture.pdf("a.pdf")));
        f.service.create(f.other.getId(), new DepotDraft("U", null, null, null, null, null), null, List.of(DepotFixture.pdf("b.pdf")));

        f.service.discardOwnedBy(f.owner.getId());

        assertThat(f.storage.count()).isZero();
        assertThat(f.documentStorage.count()).isEqualTo(1);
    }

    private static List<Long> ids(List<DepotView> views) {
        return views.stream().map(view -> view.depot().getId()).toList();
    }

    @Test
    @DisplayName("the supervisor's address is optional, checked, kept when a change does not name it and removed when blank")
    void supervisorEmail() {
        assertThatThrownBy(() -> new DepotDraft("T", null, null, null, null, null, null, "pas une adresse"))
                .isInstanceOf(BadRequestException.class);
        Long id = f.service.create(f.owner.getId(), new DepotDraft("T", null, null, null, null, null, null, " prof@univ.cm "), null,
                java.util.List.of()).depot().getId();
        assertThat(f.depots.stored(id).getSupervisorEmail()).isEqualTo("prof@univ.cm");

        f.service.update(f.viewer(f.owner), id, new DepotChanges("T2", null, null, null, null), null, java.util.List.of());
        assertThat(f.depots.stored(id).getSupervisorEmail()).isEqualTo("prof@univ.cm");

        f.service.update(f.viewer(f.owner), id, new DepotChanges(null, null, null, null, null, ""), null, java.util.List.of());
        assertThat(f.depots.stored(id).getSupervisorEmail()).isNull();
    }
}
