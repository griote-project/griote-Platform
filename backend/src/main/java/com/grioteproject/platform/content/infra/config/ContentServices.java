package com.grioteproject.platform.content.infra.config;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.content.application.AnnouncementService;
import com.grioteproject.platform.content.application.AnnouncementServiceImpl;
import com.grioteproject.platform.content.application.ArticleReviewService;
import com.grioteproject.platform.content.application.ArticleReviewServiceImpl;
import com.grioteproject.platform.content.application.ArticleService;
import com.grioteproject.platform.content.application.ArticleServiceImpl;
import com.grioteproject.platform.content.application.CommentService;
import com.grioteproject.platform.content.application.CommentServiceImpl;
import com.grioteproject.platform.content.application.ScheduledPublication;
import com.grioteproject.platform.content.application.ScheduledPublicationImpl;
import com.grioteproject.platform.content.domain.port.AnnouncementStore;
import com.grioteproject.platform.content.domain.port.ArticleStore;
import com.grioteproject.platform.content.domain.port.CommentStore;
import com.grioteproject.platform.content.domain.port.ContentEvents;
import com.grioteproject.platform.depot.application.PublishedWorks;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.shared.config.TransactionalServices;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ContentServices {

    private final TransactionalServices transactional;

    public ContentServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    ArticleService articleService(ArticleStore articles, TaxonomyService taxonomy, AccountDirectory accounts,
                                  StorageService storage, ContentEvents events) {
        return transactional.wrap(ArticleService.class, new ArticleServiceImpl(articles, taxonomy, accounts, storage, events));
    }

    @Bean
    ArticleReviewService articleReviewService(ArticleStore articles, TaxonomyService taxonomy, AccountDirectory accounts,
                                              Mailer mail, Clock clock) {
        return transactional.wrap(ArticleReviewService.class, new ArticleReviewServiceImpl(articles, taxonomy, accounts, mail, clock));
    }

    @Bean
    AnnouncementService announcementService(AnnouncementStore announcements, AccountDirectory accounts,
                                            StorageService storage, Clock clock) {
        return transactional.wrap(AnnouncementService.class, new AnnouncementServiceImpl(announcements, accounts, storage, clock));
    }

    @Bean
    ScheduledPublication scheduledPublication(ArticleStore articles, AnnouncementStore announcements, Clock clock) {
        return transactional.wrap(ScheduledPublication.class, new ScheduledPublicationImpl(articles, announcements, clock));
    }

    @Bean
    CommentService commentService(CommentStore comments, ArticleStore articles, AccountDirectory accounts,
                                  PublishedWorks works, Clock clock) {
        return transactional.wrap(CommentService.class, new CommentServiceImpl(comments, articles, accounts, works, clock));
    }
}
