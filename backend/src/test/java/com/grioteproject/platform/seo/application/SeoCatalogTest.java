package com.grioteproject.platform.seo.application;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.content.application.AnnouncementService;
import com.grioteproject.platform.content.application.AnnouncementView;
import com.grioteproject.platform.content.application.ArticleFilter;
import com.grioteproject.platform.content.application.ArticleService;
import com.grioteproject.platform.content.application.ArticleView;
import com.grioteproject.platform.content.domain.model.Announcement;
import com.grioteproject.platform.content.domain.model.Article;
import com.grioteproject.platform.depot.application.DepotFilter;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.depot.application.DepotView;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.support.MutableClock;
import com.grioteproject.platform.taxonomy.domain.model.Category;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeoCatalogTest {

    private final DepotService depots = mock(DepotService.class);
    private final ArticleService articles = mock(ArticleService.class);
    private final AnnouncementService announcements = mock(AnnouncementService.class);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-20T10:00:00Z"));
    private final SeoCatalog catalog = new SeoCatalogImpl(depots, articles, announcements, clock);

    private static final AccountSummary AWA = new AccountSummary(3L, "awa@example.com", "Awa", "Diop", Role.AUTHOR, true,
            Instant.EPOCH, Instant.EPOCH);

    private void published() {
        Depot depot = Depot.builder().id(5L).slug("detection-d-intrusions").title("Détection d'intrusions par apprentissage").description("<p>Un mémoire sur la cybersécurité.</p>")
                .updatedAt(Instant.parse("2026-12-01T00:00:00Z")).build();
        Article article = Article.builder().id(7L).title("Publier sa recherche").content("<p>Pourquoi et comment.</p>")
                .updatedAt(Instant.parse("2026-12-10T00:00:00Z")).build();
        Announcement announcement = Announcement.builder().id(9L).title("Nouvelle édition").content("Rendez-vous en janvier.")
                .updatedAt(Instant.parse("2026-12-05T00:00:00Z")).build();
        Category category = Category.builder().name("Cybersécurité").build();
        when(depots.list(any(), any())).thenReturn(List.of(new DepotView(depot, category, List.of(), AWA, Set.of())));
        when(articles.list(any(), any())).thenReturn(List.of(new ArticleView(article, AWA, null, List.of())));
        when(announcements.listPublished()).thenReturn(List.of(new AnnouncementView(announcement, null)));
    }

    @Test
    @DisplayName("published theses, articles and announcements are listed, the latest change first, read as a visitor")
    void listsWhatAVisitorMayRead() {
        published();

        List<SeoPage> pages = catalog.listPages();

        assertThat(pages).extracting(SeoPage::path).containsExactly("/articles/7", "/annonces/9", "/depots/detection-d-intrusions");
        assertThat(pages.get(2).description()).isEqualTo("Un mémoire sur la cybersécurité.");
        assertThat(pages.get(2).author()).isEqualTo("Awa Diop");
        assertThat(pages.get(2).section()).isEqualTo("Cybersécurité");
        verify(depots).list(Viewer.anonymous(), DepotFilter.none());
        verify(articles).list(Viewer.anonymous(), ArticleFilter.none());
    }

    @Test
    @DisplayName("a page is found by its kind and id, and an unknown one is absent")
    void findsAPage() {
        published();

        assertThat(catalog.findPage(SeoKind.DEPOT, "5")).isPresent();
        assertThat(catalog.findPage(SeoKind.DEPOT, "detection-d-intrusions")).isPresent();
        assertThat(catalog.findPage(SeoKind.DEPOT, "7")).isEmpty();
        assertThat(catalog.findPage(SeoKind.ARTICLE, "7")).isPresent();
    }

    @Test
    @DisplayName("the lists are read once for a few minutes, then again")
    void readsOnceInAWhile() {
        published();

        catalog.listPages();
        catalog.findPage(SeoKind.DEPOT, "5");
        verify(depots, times(1)).list(any(), any());

        clock.advance(Duration.ofMinutes(6));
        catalog.listPages();
        verify(depots, times(2)).list(any(), any());
    }

    @Test
    @DisplayName("a page put online since the last reading is found within seconds: links are shared at once")
    void findsAPageJustPublished() {
        when(depots.list(any(), any())).thenReturn(List.of());
        catalog.listPages();
        published();

        assertThat(catalog.findPage(SeoKind.DEPOT, "5")).isEmpty();
        clock.advance(Duration.ofSeconds(11));
        assertThat(catalog.findPage(SeoKind.DEPOT, "5")).isPresent();
    }
}
