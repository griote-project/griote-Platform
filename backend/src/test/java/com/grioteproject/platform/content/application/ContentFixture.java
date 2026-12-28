package com.grioteproject.platform.content.application;

import com.grioteproject.platform.support.Pictures;
import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountDirectoryImpl;
import com.grioteproject.platform.account.application.InMemoryAccountStore;
import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.content.domain.model.ArticleViewed;
import com.grioteproject.platform.content.domain.port.ContentEvents;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.storage.domain.Upload;
import com.grioteproject.platform.support.InMemoryStorage;
import com.grioteproject.platform.support.MutableClock;
import com.grioteproject.platform.taxonomy.application.CategoryChanges;
import com.grioteproject.platform.taxonomy.application.InMemoryCategoryStore;
import com.grioteproject.platform.taxonomy.application.InMemoryTagStore;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;
import com.grioteproject.platform.taxonomy.application.TaxonomyServiceImpl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;

/** The collaborators every content use-case test needs, wired the way the application wires them. */
final class ContentFixture {

    final InMemoryArticleStore articles = new InMemoryArticleStore();
    final InMemoryAnnouncementStore announcements = new InMemoryAnnouncementStore();
    final InMemoryCommentStore commentStore = new InMemoryCommentStore();
    final InMemoryStorage storage = new InMemoryStorage();
    final InMemoryAccountStore accounts = new InMemoryAccountStore();
    final AccountDirectory directory = new AccountDirectoryImpl(accounts);
    final TaxonomyService taxonomy = new TaxonomyServiceImpl(new InMemoryCategoryStore(), new InMemoryTagStore());
    final Mailer mail = mock(Mailer.class);
    final List<ArticleViewed> viewed = new ArrayList<>();
    final ContentEvents events = viewed::add;
    final Clock clock = Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC);

    final ArticleService service = new ArticleServiceImpl(articles, taxonomy, directory, storage, events);
    final ArticleReviewService review = new ArticleReviewServiceImpl(articles, taxonomy, directory, mail, clock);
    final MutableClock time = new MutableClock(Instant.parse("2026-06-01T10:00:00Z"));
    final CommentService comments = new CommentServiceImpl(commentStore, articles, directory, owners -> Map.of(), time);
    final AnnouncementService announcementService = new AnnouncementServiceImpl(announcements, directory, storage, clock);

    final Account author = account("author@example.com", Role.ADMIN);
    final Account other = account("other@example.com", Role.USER);
    final Account admin = account("admin@example.com", Role.ADMIN);

    Account account(String email, Role role) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("Awa").lastName("D")
                .role(role).emailVerified(true).build());
    }

    Viewer viewer(Account account) {
        return new Viewer(account.getId(), account.isAdmin());
    }

    static Upload image(String name) {
        return new Upload(name, "image/png", Pictures.png(3));
    }

    Long category(String name) {
        return taxonomy.createCategory(new CategoryChanges(name, null, null)).getId();
    }

    Long tag(String name) {
        return taxonomy.createTag(name).getId();
    }

    ArticleView draft(Account by, String title) {
        return service.create(viewer(by), new ArticleDraft(title, null, "<p>Un texte</p>", null, List.of(), null, null), null);
    }

    ArticleView published(Account by, String title) {
        ArticleView created = draft(by, title);
        review.submit(by.getId(), created.article().getId());
        return review.approve(created.article().getId());
    }
}
