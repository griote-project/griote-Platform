package com.grioteproject.platform.content.application;

import com.grioteproject.platform.content.domain.model.ArticleKind;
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

class ArticleServiceTest {

    private final ContentFixture f = new ContentFixture();

    @Test
    @DisplayName("an article is created as a draft by a member of the team, with a slug, a reading time, its tags and category")
    void createsADraft() {
        Long category = f.category("Histoire");
        Long tag = f.tag("Afrique");

        ArticleView view = f.service.create(f.viewer(f.author),
                new ArticleDraft(" Mon article ", " Un sous-titre ", "<p>" + "mot ".repeat(450) + "</p>", category,
                        List.of(tag, tag), null, null), null);

        assertThat(view.article().getAuthorId()).isEqualTo(f.author.getId());
        assertThat(view.article().getTitle()).isEqualTo("Mon article");
        assertThat(view.article().getSubtitle()).isEqualTo("Un sous-titre");
        assertThat(view.article().getSlug()).isEqualTo("mon-article");
        assertThat(view.article().getReview().status()).isEqualTo(ReviewStatus.DRAFT);
        assertThat(view.article().getReadTimeMinutes()).isEqualTo(3);
        assertThat(view.author().id()).isEqualTo(f.author.getId());
        assertThat(view.category().getName()).isEqualTo("Histoire");
        assertThat(view.tags()).extracting("name").containsExactly("Afrique");
    }

    @Test
    @DisplayName("what could run in a reader's browser is removed from the content before it is stored")
    void cleansTheContent() {
        ArticleView view = f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", null, "<p onclick=\"x()\">Texte</p><script>alert(1)</script>", null, null, null, null), null);

        assertThat(view.article().getContent()).isEqualTo("<p>Texte</p>");
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author),
                new ArticleDraft("Autre titre", null, "<script>alert(1)</script>", null, null, null, null), null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("two articles with the same title get different slugs")
    void slugsAreUnique() {
        f.draft(f.author, "Même titre");

        assertThat(f.draft(f.admin, "Même titre").article().getSlug()).isEqualTo("meme-titre-2");
    }

    @Test
    @DisplayName("the team can start an article as a draft, waiting for review or already published, never archived or refused")
    void startingStatus() {
        ArticleView pending = f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", null, "texte", null, null, ReviewStatus.PENDING, null), null);
        ArticleView published = f.service.create(f.viewer(f.author),
                new ArticleDraft("Direct", null, "texte", null, null, ReviewStatus.PUBLISHED, null), null);

        assertThat(pending.article().getReview().status()).isEqualTo(ReviewStatus.PENDING);
        assertThat(published.article().getReview().status()).isEqualTo(ReviewStatus.PUBLISHED);
        assertThat(published.article().getReview().publishedAt()).isNotNull();
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", null, "texte", null, null, ReviewStatus.ARCHIVED, null), null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("a member who is not on the team cannot write an article")
    void membersDoNotWrite() {
        assertThatThrownBy(() -> f.service.create(f.viewer(f.other),
                new ArticleDraft("Titre", null, "texte", null, null, null, null), null))
                .isInstanceOf(ForbiddenException.class);
        assertThat(f.service.list(f.viewer(f.admin), ArticleFilter.none())).isEmpty();
    }

    @Test
    @DisplayName("a missing or short title, no content, an unknown category or tag, or a cover that is not an image stores nothing")
    void refusesBadInput() {
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft(" ", null, "texte", null, null, null, null), null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft("ab", null, "texte", null, null, null, null), null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft("Titre", null, " ", null, null, null, null), null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft("Titre", null, "texte", 99L, null, null, null), null))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft("Titre", null, "texte", null, List.of(99L), null, null), null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> f.service.create(f.viewer(f.author), new ArticleDraft("Titre", null, "texte", null, null, null, null),
                new Upload("a.pdf", "application/pdf", new byte[]{1})))
                .isInstanceOf(BadRequestException.class);

        assertThat(f.storage.count()).isZero();
        assertThat(f.service.list(f.viewer(f.admin), ArticleFilter.none())).isEmpty();
    }

    @Test
    @DisplayName("a cover is stored, and a new one replaces the previous one in storage")
    void cover() {
        ArticleView created = f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", null, "texte", null, null, null, null), ContentFixture.image("a.png"));
        String first = created.article().getCoverImage();
        assertThat(first).startsWith("/api/files/");
        assertThat(f.storage.count()).isEqualTo(1);

        ArticleView updated = f.service.update(f.viewer(f.author), created.article().getId(),
                new ArticleChanges(null, null, null, null, null, null), ContentFixture.image("b.png"));

        assertThat(updated.article().getCoverImage()).isNotEqualTo(first);
        assertThat(f.storage.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("an update changes only what is given, recomputes the reading time and replaces the tags")
    void updates() {
        Long tag = f.tag("Afrique");
        Long other = f.tag("Culture");
        ArticleView created = f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", "Sub", "court", null, List.of(tag), null, null), null);

        ArticleView updated = f.service.update(f.viewer(f.author), created.article().getId(),
                new ArticleChanges("Nouveau titre", null, "mot ".repeat(500), null, List.of(other), null), null);

        assertThat(updated.article().getTitle()).isEqualTo("Nouveau titre");
        assertThat(updated.article().getSubtitle()).isEqualTo("Sub");
        assertThat(updated.article().getSlug()).isEqualTo("titre");
        assertThat(updated.article().getReadTimeMinutes()).isEqualTo(3);
        assertThat(updated.tags()).extracting("name").containsExactly("Culture");
        assertThat(f.articles.stored(created.article().getId()).getTitle()).isEqualTo("Nouveau titre");
    }

    @Test
    @DisplayName("only the team may change or delete an article; a draft stays hidden from members")
    void ownership() {
        Long id = f.draft(f.author, "Titre").article().getId();
        Long publishedId = f.published(f.author, "Publié").article().getId();

        assertThatThrownBy(() -> f.service.update(f.viewer(f.other), id, new ArticleChanges("Autre", null, null, null, null, null), null))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.service.update(f.viewer(f.other), publishedId, new ArticleChanges("Autre", null, null, null, null, null), null))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> f.service.delete(f.viewer(f.other), publishedId)).isInstanceOf(ForbiddenException.class);

        f.service.update(f.viewer(f.admin), publishedId, new ArticleChanges("Corrigé", null, null, null, null, null), null);
        f.service.delete(f.viewer(f.admin), id);

        assertThat(f.articles.stored(publishedId).getTitle()).isEqualTo("Corrigé");
        assertThat(f.articles.contains(id)).isFalse();
    }

    @Test
    @DisplayName("deleting an article removes its cover from storage")
    void deleteRemovesCover() {
        ArticleView created = f.service.create(f.viewer(f.author),
                new ArticleDraft("Titre", null, "texte", null, null, null, null), ContentFixture.image("a.png"));

        f.service.delete(f.viewer(f.admin), created.article().getId());

        assertThat(f.storage.count()).isZero();
    }

    @Test
    @DisplayName("unpublished articles do not exist for outsiders, visitors included")
    void visibility() {
        Long id = f.draft(f.author, "Brouillon").article().getId();

        assertThatThrownBy(() -> f.service.read(Viewer.anonymous(), id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> f.service.read(f.viewer(f.other), id)).isInstanceOf(NotFoundException.class);
        assertThat(f.service.read(f.viewer(f.author), id).article().getId()).isEqualTo(id);
        assertThat(f.service.read(f.viewer(f.admin), id).article().getId()).isEqualTo(id);
    }

    @Test
    @DisplayName("reading a published article counts a view for others, not for its author, and tells the platform")
    void views() {
        Long id = f.published(f.author, "Publié").article().getId();

        f.service.read(Viewer.anonymous(), id);
        f.service.read(f.viewer(f.other), id);
        ArticleView seen = f.service.read(f.viewer(f.author), id);

        assertThat(f.articles.views(id)).isEqualTo(2);
        assertThat(seen.article().getViewCount()).isEqualTo(2);
        assertThat(f.viewed).extracting("viewerId").containsExactly(null, f.other.getId());
    }

    @Test
    @DisplayName("the list shows visitors and members what is published, the team everything, and the count agrees")
    void lists() {
        f.published(f.author, "Publié");
        f.draft(f.author, "Brouillon auteur");
        f.draft(f.admin, "Brouillon collègue");

        assertThat(f.service.list(Viewer.anonymous(), ArticleFilter.none())).hasSize(1);
        assertThat(f.service.list(f.viewer(f.other), ArticleFilter.none())).hasSize(1);
        assertThat(f.service.list(f.viewer(f.admin), ArticleFilter.none())).hasSize(3);
        assertThat(f.service.count(Viewer.anonymous(), ArticleFilter.none())).isEqualTo(1);
        assertThat(f.service.count(f.viewer(f.admin), ArticleFilter.none())).isEqualTo(3);
        assertThat(f.service.count(f.viewer(f.admin), new ArticleFilter(ReviewStatus.DRAFT, f.admin.getId(), null, null))).isEqualTo(1);
    }

    @Test
    @DisplayName("discarding what an account wrote removes the covers of all its articles")
    void discardsCovers() {
        f.service.create(f.viewer(f.author), new ArticleDraft("Un titre", null, "texte", null, null, null, null), ContentFixture.image("a.png"));
        f.service.create(f.viewer(f.author), new ArticleDraft("Deux titres", null, "texte", null, null, null, null), ContentFixture.image("b.png"));
        f.service.create(f.viewer(f.admin), new ArticleDraft("Autre", null, "texte", null, null, null, null), ContentFixture.image("c.png"));

        f.service.discardWrittenBy(f.author.getId());

        assertThat(f.storage.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("an article has the kind it was given, OTHER by default, and the team can change it; the list narrows to a kind")
    void kinds() {
        ArticleView plain = f.draft(f.author, "Sans type");
        ArticleView training = f.service.create(f.viewer(f.author),
                new ArticleDraft("Une formation", null, "texte", null, null, ReviewStatus.PUBLISHED, ArticleKind.TRAINING), null);

        assertThat(plain.article().getKind()).isEqualTo(ArticleKind.OTHER);
        assertThat(training.article().getKind()).isEqualTo(ArticleKind.TRAINING);
        assertThat(f.service.list(f.viewer(f.admin), new ArticleFilter(null, null, null, ArticleKind.TRAINING))).hasSize(1);

        ArticleView changed = f.service.update(f.viewer(f.admin), plain.article().getId(),
                new ArticleChanges(null, null, null, null, null, ArticleKind.INFORMATION), null);
        assertThat(changed.article().getKind()).isEqualTo(ArticleKind.INFORMATION);
        assertThat(f.service.count(f.viewer(f.admin), new ArticleFilter(null, null, null, ArticleKind.INFORMATION))).isEqualTo(1);
    }
}
