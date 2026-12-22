package com.grioteproject.platform.seo.application;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.content.application.AnnouncementService;
import com.grioteproject.platform.content.application.AnnouncementView;
import com.grioteproject.platform.content.application.ArticleFilter;
import com.grioteproject.platform.content.application.ArticleService;
import com.grioteproject.platform.content.application.ArticleView;
import com.grioteproject.platform.depot.application.DepotFilter;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.depot.application.DepotView;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.seo.domain.model.Excerpts;
import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.StoredFiles;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SeoCatalogImpl implements SeoCatalog {

    /** A crawler may ask for every page in a row: the lists are read once in a while, not once per request. */
    private static final Duration FRESHNESS = Duration.ofMinutes(5);
    private static final int DESCRIPTION = 200;

    private record Cached(Instant at, List<SeoPage> pages) {
    }

    private final DepotService depots;
    private final ArticleService articles;
    private final AnnouncementService announcements;
    private final Clock clock;
    private volatile Cached cached;

    public SeoCatalogImpl(DepotService depots, ArticleService articles, AnnouncementService announcements, Clock clock) {
        this.depots = depots;
        this.articles = articles;
        this.announcements = announcements;
        this.clock = clock;
    }

    @Override
    public List<SeoPage> listPages() {
        Cached current = cached;
        Instant now = clock.instant();
        if (current == null || current.at().plus(FRESHNESS).isBefore(now)) {
            current = new Cached(now, load());
            cached = current;
        }
        return current.pages();
    }

    @Override
    public Optional<SeoPage> findPage(SeoKind kind, Long id) {
        return listPages().stream().filter(page -> page.kind() == kind && page.id().equals(id)).findFirst();
    }

    private List<SeoPage> load() {
        Viewer visitor = Viewer.anonymous();
        List<SeoPage> pages = new ArrayList<>();
        // The anonymous viewer is the rule: what a visitor cannot read is never described to a crawler.
        depots.list(visitor, DepotFilter.none()).stream().map(this::page).forEach(pages::add);
        articles.list(visitor, ArticleFilter.none()).stream().map(this::page).forEach(pages::add);
        announcements.listPublished().stream().map(this::page).forEach(pages::add);
        pages.sort(Comparator.comparing(SeoPage::modified, Comparator.nullsLast(Comparator.reverseOrder())));
        return List.copyOf(pages);
    }

    private SeoPage page(DepotView view) {
        var depot = view.depot();
        boolean publication = depot.getKind() == DepotKind.PUBLICATION;
        return new SeoPage(SeoKind.DEPOT, depot.getId(), depot.getTitle(), Excerpts.of(depot.getDescription(), DESCRIPTION),
                StoredFiles.publicPath(depot.getCoverImage()), depot.getReview().publishedAt(), depot.getUpdatedAt(),
                name(view.owner()), view.category() == null ? null : view.category().getName(), names(view.tags()),
                publication ? depot.getDetails().researchUnit() : depot.getDetails().institution(), publication);
    }

    private SeoPage page(ArticleView view) {
        var article = view.article();
        String summary = article.getSubtitle() != null && !article.getSubtitle().isBlank() ? article.getSubtitle() : article.getContent();
        return new SeoPage(SeoKind.ARTICLE, article.getId(), article.getTitle(), Excerpts.of(summary, DESCRIPTION),
                StoredFiles.publicPath(article.getCoverImage()), article.getReview().publishedAt(), article.getUpdatedAt(),
                name(view.author()), view.category() == null ? null : view.category().getName(), names(view.tags()), null);
    }

    private SeoPage page(AnnouncementView view) {
        var announcement = view.announcement();
        return new SeoPage(SeoKind.ANNOUNCEMENT, announcement.getId(), announcement.getTitle(),
                Excerpts.of(announcement.getContent(), DESCRIPTION), StoredFiles.publicPath(announcement.getCoverImage()),
                announcement.getPublishedAt(), announcement.getUpdatedAt(), null, null, List.of(), null);
    }

    private static String name(AccountSummary account) {
        return account == null ? null : (account.firstName() + " " + account.lastName()).trim();
    }

    private static List<String> names(List<Tag> tags) {
        return tags == null ? List.of() : tags.stream().map(Tag::getName).toList();
    }
}
