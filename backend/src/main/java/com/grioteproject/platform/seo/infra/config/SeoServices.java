package com.grioteproject.platform.seo.infra.config;

import com.grioteproject.platform.content.application.AnnouncementService;
import com.grioteproject.platform.content.application.ArticleService;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.seo.application.SeoCatalog;
import com.grioteproject.platform.seo.application.SeoCatalogImpl;
import com.grioteproject.platform.seo.application.SharePreviews;
import com.grioteproject.platform.seo.application.SharePreviewsImpl;
import com.grioteproject.platform.seo.domain.port.ShareImages;
import com.grioteproject.platform.shared.config.TransactionalServices;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class SeoServices {

    private final TransactionalServices transactional;

    public SeoServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    SeoCatalog seoCatalog(DepotService depots, ArticleService articles, AnnouncementService announcements, Clock clock) {
        return transactional.wrap(SeoCatalog.class, new SeoCatalogImpl(depots, articles, announcements, clock));
    }

    /** No transaction of its own: drawing takes time and must not hold a connection. */
    @Bean
    SharePreviews sharePreviews(SeoCatalog catalog, ShareImages images) {
        return new SharePreviewsImpl(catalog, images);
    }
}
