package com.grioteproject.platform.analytics.infra.config;

import com.grioteproject.platform.account.application.AccountStatistics;
import com.grioteproject.platform.analytics.application.AddressRetention;
import com.grioteproject.platform.analytics.application.AddressRetentionImpl;
import com.grioteproject.platform.analytics.application.AnalyticsRecorder;
import com.grioteproject.platform.analytics.application.AnalyticsRecorderImpl;
import com.grioteproject.platform.analytics.application.AnalyticsService;
import com.grioteproject.platform.analytics.application.AnalyticsServiceImpl;
import com.grioteproject.platform.analytics.application.StatsService;
import com.grioteproject.platform.analytics.application.StatsServiceImpl;
import com.grioteproject.platform.analytics.domain.port.AnalyticsCache;
import com.grioteproject.platform.analytics.domain.port.AnalyticsEventStore;
import com.grioteproject.platform.analytics.domain.port.AnalyticsReport;
import com.grioteproject.platform.analytics.infra.web.AnalyticsRequestFilter;
import com.grioteproject.platform.content.application.ContentStatistics;
import com.grioteproject.platform.depot.application.DepotStatistics;
import com.grioteproject.platform.shared.config.TransactionalServices;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Clock;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class AnalyticsServices {

    /** In front of Spring Security's chain (order -100), so refused requests are seen too. */
    private static final int BEFORE_SECURITY = -101;
    private static final int PENDING_WRITES = 2000;

    private final TransactionalServices transactional;

    public AnalyticsServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    AnalyticsRecorder analyticsRecorder(AnalyticsEventStore events) {
        return transactional.wrap(AnalyticsRecorder.class, new AnalyticsRecorderImpl(events));
    }

    @Bean
    AnalyticsService analyticsService(AnalyticsReport report, AnalyticsCache cache, DepotStatistics depots,
                                      ContentStatistics articles, Clock clock) {
        return transactional.wrap(AnalyticsService.class, new AnalyticsServiceImpl(report, cache, depots, articles, clock));
    }

    @Bean
    AddressRetention addressRetention(AnalyticsEventStore events, Clock clock) {
        return transactional.wrap(AddressRetention.class, new AddressRetentionImpl(events, clock));
    }

    @Bean
    StatsService statsService(AccountStatistics accounts, DepotStatistics depots, TaxonomyService taxonomy, Clock clock) {
        return transactional.wrap(StatsService.class, new StatsServiceImpl(accounts, depots, taxonomy, clock));
    }

    /** One writer thread and a bounded queue: when it is full, new events are dropped rather than waited for. */
    @Bean(destroyMethod = "shutdown")
    ThreadPoolExecutor analyticsWriter() {
        ThreadPoolExecutor writer = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(PENDING_WRITES), runnable -> {
                    Thread thread = new Thread(runnable, "analytics-writer");
                    thread.setDaemon(true);
                    return thread;
                }, new ThreadPoolExecutor.DiscardPolicy());
        return writer;
    }

    @Bean
    FilterRegistrationBean<AnalyticsRequestFilter> analyticsRequestFilter(AnalyticsRecorder recorder, JwtDecoder tokens,
                                                                          ThreadPoolExecutor analyticsWriter) {
        FilterRegistrationBean<AnalyticsRequestFilter> registration =
                new FilterRegistrationBean<>(new AnalyticsRequestFilter(recorder, tokens, (Executor) analyticsWriter));
        registration.setOrder(BEFORE_SECURITY);
        return registration;
    }
}
