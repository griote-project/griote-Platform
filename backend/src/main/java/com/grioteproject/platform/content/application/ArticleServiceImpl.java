package com.grioteproject.platform.content.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.content.domain.model.Article;
import com.grioteproject.platform.content.domain.model.ArticleKind;
import com.grioteproject.platform.content.domain.model.ArticleSearch;
import com.grioteproject.platform.content.domain.model.ArticleViewed;
import com.grioteproject.platform.content.domain.model.RichText;
import com.grioteproject.platform.content.domain.port.ArticleStore;
import com.grioteproject.platform.content.domain.port.ContentEvents;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.publication.ReviewStatus;
import com.grioteproject.platform.shared.publication.Reviewed;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.storage.domain.CoverImages;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.storage.domain.Upload;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ArticleServiceImpl implements ArticleService {
    private final ArticleStore articles;
    private final TaxonomyService taxonomy;
    private final StorageService storage;
    private final ContentEvents events;
    private final ArticleLookup lookup;
    private final ArticleViews views;

    public ArticleServiceImpl(ArticleStore articles, TaxonomyService taxonomy, AccountDirectory accounts,
                              StorageService storage, ContentEvents events) {
        this.articles = articles;
        this.taxonomy = taxonomy;
        this.storage = storage;
        this.events = events;
        this.lookup = new ArticleLookup(articles);
        this.views = new ArticleViews(taxonomy, accounts);
    }

    @Override
    public ArticleView create(Viewer author, ArticleDraft draft, Upload cover) {
        ArticleLookup.requireTeam(author);
        String title = title(draft.title());
        String content = content(draft.content());
        ReviewStatus status = draft.status() == null ? ReviewStatus.DRAFT : draft.status();
        if (status == ReviewStatus.ARCHIVED || status == ReviewStatus.REJECTED || status == ReviewStatus.CHANGES_REQUESTED) {
            throw new BadRequestException("Un article commence comme brouillon, en attente de relecture ou publié.");
        }
        checkClassification(draft.categoryId(), draft.tagIds());
        String coverImage = CoverImages.resolveOptional(storage, cover, null, null);
        try {
            Article article = Article.builder().authorId(author.accountId()).categoryId(draft.categoryId()).kind(draft.kind() == null ? ArticleKind.OTHER : draft.kind()).title(title)
                    .slug(Slugs.uniqueFrom(title, articles::slugTaken)).subtitle(blankToNull(draft.subtitle()))
                    .coverImage(coverImage).review(Reviewed.ofStatus(status)).tagIds(distinct(draft.tagIds())).build();
            article.rewrite(content);
            return views.of(articles.save(article));
        } catch (RuntimeException failed) {
            // The database rolls back; a cover already in storage would be an orphan, so it goes too.
            CoverImages.discard(storage, coverImage);
            throw failed;
        }
    }

    @Override
    public ArticleView update(Viewer viewer, Long id, ArticleChanges changes, Upload cover) {
        Article article = lookup.editableBy(viewer, id);
        if (changes.title() != null) article.setTitle(title(changes.title()));
        if (changes.subtitle() != null) article.setSubtitle(blankToNull(changes.subtitle()));
        if (changes.content() != null) article.rewrite(content(changes.content()));
        if (changes.categoryId() != null || changes.tagIds() != null) {
            checkClassification(changes.categoryId(), changes.tagIds());
        }
        if (changes.categoryId() != null) article.setCategoryId(changes.categoryId());
        if (changes.kind() != null) article.setKind(changes.kind());
        if (changes.tagIds() != null) article.setTagIds(distinct(changes.tagIds()));
        String previous = article.getCoverImage();
        String coverImage = CoverImages.resolveOptional(storage, cover, null, previous);
        article.setCoverImage(coverImage);
        article.setUpdatedAt(Instant.now());
        try {
            articles.save(article);
        } catch (RuntimeException failed) {
            if (coverImage != null && !coverImage.equals(previous)) CoverImages.discard(storage, coverImage);
            throw failed;
        }
        if (previous != null && !previous.equals(coverImage)) CoverImages.discard(storage, previous);
        return views.of(lookup.required(id));
    }

    @Override
    public void delete(Viewer viewer, Long id) {
        Article article = lookup.editableBy(viewer, id);
        articles.delete(id);
        CoverImages.discard(storage, article.getCoverImage());
    }

    @Override
    public ArticleView read(Viewer viewer, Long id) {
        Article article = lookup.visibleTo(viewer, id);
        if (article.isPublished() && !viewer.isOwner(article.getAuthorId())) {
            articles.incrementViews(id);
            article.setViewCount(article.getViewCount() + 1);
            events.viewed(new ArticleViewed(id, viewer.accountId()));
        }
        return views.of(article);
    }

    @Override
    public List<ArticleView> list(Viewer viewer, ArticleFilter filter) {
        return views.ofAll(articles.search(search(viewer, filter)));
    }

    @Override
    public long count(Viewer viewer, ArticleFilter filter) {
        return articles.count(search(viewer, filter));
    }

    @Override
    public void discardWrittenBy(Long accountId) {
        for (Article article : articles.search(new ArticleSearch(accountId, null, null, true, accountId, null))) {
            CoverImages.discard(storage, article.getCoverImage());
        }
    }

    private static ArticleSearch search(Viewer viewer, ArticleFilter filter) {
        return new ArticleSearch(filter.authorId(), filter.categoryId(), filter.status(), viewer.admin(), viewer.accountId(), filter.kind());
    }

    private void checkClassification(Long categoryId, List<Long> tagIds) {
        if (categoryId != null) taxonomy.requireCategory(categoryId);
        taxonomy.requireTags(tagIds);
    }

    private static List<Long> distinct(List<Long> ids) {
        return ids == null ? new ArrayList<>() : new ArrayList<>(ids.stream().distinct().toList());
    }

    private static String title(String value) {
        if (value == null || value.isBlank()) throw new BadRequestException("Le titre est obligatoire.");
        String clean = value.strip();
        if (clean.length() < 3) throw new BadRequestException("Le titre doit contenir au moins 3 caractères.");
        if (clean.length() > 255) throw new BadRequestException("Le titre ne doit pas dépasser 255 caractères.");
        return clean;
    }

    private static String content(String value) {
        String clean = RichText.clean(value);
        if (clean == null || clean.isBlank()) throw new BadRequestException("Le contenu est obligatoire.");
        return clean;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip();
        if (clean.length() > 500) throw new BadRequestException("Le sous-titre ne doit pas dépasser 500 caractères.");
        return clean;
    }
}
