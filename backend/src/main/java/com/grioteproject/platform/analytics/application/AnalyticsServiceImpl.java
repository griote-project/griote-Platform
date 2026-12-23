package com.grioteproject.platform.analytics.application;

import com.grioteproject.platform.analytics.domain.model.CountryActivity;
import com.grioteproject.platform.analytics.domain.model.DayCount;
import com.grioteproject.platform.analytics.domain.model.EntityCount;
import com.grioteproject.platform.analytics.domain.model.EntityType;
import com.grioteproject.platform.analytics.domain.model.ErrorCounts;
import com.grioteproject.platform.analytics.domain.model.EventOverview;
import com.grioteproject.platform.analytics.domain.model.EventType;
import com.grioteproject.platform.analytics.domain.model.Funnel;
import com.grioteproject.platform.analytics.domain.model.HeatCell;
import com.grioteproject.platform.analytics.domain.model.HourLatency;
import com.grioteproject.platform.analytics.domain.model.RequestFailure;
import com.grioteproject.platform.analytics.domain.port.AnalyticsCache;
import com.grioteproject.platform.analytics.domain.port.AnalyticsReport;
import com.grioteproject.platform.content.application.ContentStatistics;
import com.grioteproject.platform.depot.application.DepotStatistics;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

public class AnalyticsServiceImpl implements AnalyticsService {

    // How long each figure may be stale, by how fast it moves and how costly it is to compute.
    private static final Duration OVERVIEW = Duration.ofSeconds(30);
    private static final Duration SERIES = Duration.ofMinutes(2);
    private static final Duration GEOGRAPHY = Duration.ofMinutes(5);
    private static final Duration TOP = Duration.ofMinutes(2);
    private static final Duration HEATMAP = Duration.ofMinutes(5);
    private static final Duration PERFORMANCE = Duration.ofMinutes(1);
    private static final Duration ERRORS = Duration.ofSeconds(30);
    private static final Duration FUNNEL = Duration.ofMinutes(5);

    private static final int MAX_DAYS = 365;
    private static final int MAX_HEATMAP_DAYS = 90;
    private static final int MAX_HOURS = 168;
    private static final int MAX_ROWS = 200;
    // Rankings drop contents deleted since; asking for more rows keeps the list full.
    private static final int RANKING_MARGIN = 2;

    private final AnalyticsReport report;
    private final AnalyticsCache cache;
    private final DepotStatistics depots;
    private final ContentStatistics articles;
    private final Clock clock;

    public AnalyticsServiceImpl(AnalyticsReport report, AnalyticsCache cache, DepotStatistics depots,
                                ContentStatistics articles, Clock clock) {
        this.report = report;
        this.cache = cache;
        this.depots = depots;
        this.articles = articles;
        this.clock = clock;
    }

    @Override
    public OverviewKpis findOverview() {
        return cache.remember("overview", OVERVIEW, () -> {
            EventOverview counts = report.overview(clock.instant());
            return new OverviewKpis(counts.downloadsLast24h(), delta(counts.downloadsLast24h(), counts.downloadsPrevious24h()),
                    counts.activeAccountsLast24h(), counts.signupsLast7d(),
                    delta(counts.signupsLast7d(), counts.signupsPrevious7d()), counts.eventsLast7d(), counts.serverErrorsLastHour());
        });
    }

    @Override
    public List<DayCount> listDownloadSeries(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("download_series_" + span, SERIES, () -> report.perDay(EventType.DOWNLOAD, since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<DayCount> listActivitySeries(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("activity_series_" + span, SERIES, () -> report.perDay(null, since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<DayCount> listVisitorSeries(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("visitor_series_" + span, SERIES, () -> report.visitorsPerDay(since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<DayCount> listViewSeries(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("view_series_" + span, SERIES, () -> report.perDay(EventType.VIEW, since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<DayCount> listSignupSeries(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("signup_series_" + span, SERIES, () -> report.perDay(EventType.SIGNUP, since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<CountryActivity> listGeography(int days) {
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("geography_" + span, GEOGRAPHY, () -> report.countries(since(span, ChronoUnit.DAYS), 60));
    }

    @Override
    public List<TopDepot> listTopDepots(int limit, int days) {
        int size = clamp(limit, 10, MAX_ROWS);
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("top_depots_" + size + "_" + span, TOP, () -> {
            List<EntityCount> ranked = report.topEntities(EventType.DOWNLOAD, EntityType.DEPOT, since(span, ChronoUnit.DAYS),
                    Math.min(size * RANKING_MARGIN, MAX_ROWS));
            Map<Long, String> titles = depots.titles(ranked.stream().map(EntityCount::entityId).toList());
            return ranked.stream().filter(row -> titles.containsKey(row.entityId()))
                    .map(row -> new TopDepot(row.entityId(), titles.get(row.entityId()), row.count(), row.uniqueVisitors()))
                    .limit(size).toList();
        });
    }

    @Override
    public List<TopArticle> listTopArticles(int limit, int days) {
        int size = clamp(limit, 10, MAX_ROWS);
        int span = clamp(days, 30, MAX_DAYS);
        return cache.remember("top_articles_" + size + "_" + span, TOP, () -> {
            List<EntityCount> ranked = report.topEntities(EventType.VIEW, EntityType.ARTICLE, since(span, ChronoUnit.DAYS),
                    Math.min(size * RANKING_MARGIN, MAX_ROWS));
            Map<Long, String> titles = articles.articleTitles(ranked.stream().map(EntityCount::entityId).toList());
            return ranked.stream().filter(row -> titles.containsKey(row.entityId()))
                    .map(row -> new TopArticle(row.entityId(), titles.get(row.entityId()), row.count()))
                    .limit(size).toList();
        });
    }

    @Override
    public List<HeatCell> listHeatmap(int days) {
        int span = clamp(days, 7, MAX_HEATMAP_DAYS);
        return cache.remember("heatmap_" + span, HEATMAP, () -> report.heatmap(since(span, ChronoUnit.DAYS)));
    }

    @Override
    public List<HourLatency> listPerformance(int hours) {
        int span = clamp(hours, 24, MAX_HOURS);
        return cache.remember("api_perf_" + span, PERFORMANCE, () -> report.latency(since(span, ChronoUnit.HOURS)));
    }

    @Override
    public ErrorSummary findErrorRate(int hours) {
        int span = clamp(hours, 24, MAX_HOURS);
        return cache.remember("error_rate_" + span, ERRORS, () -> {
            ErrorCounts counts = report.errors(since(span, ChronoUnit.HOURS));
            double rate = counts.requests() == 0 ? 0 : Math.round(counts.failures() * 10_000.0 / counts.requests()) / 100.0;
            return new ErrorSummary(counts.serverErrors(), counts.failures(), counts.requests(), rate);
        });
    }

    @Override
    public List<RequestFailure> listRecentErrors(int limit) {
        int size = clamp(limit, 50, MAX_ROWS);
        return cache.remember("recent_errors_" + size, ERRORS, () -> report.recentFailures(size));
    }

    @Override
    public Funnel findFunnel() {
        return cache.remember("user_funnel", FUNNEL, () -> report.funnel(since(30, ChronoUnit.DAYS)));
    }

    @Override
    public void flushCache(String key) {
        cache.flush(key == null || key.isBlank() ? null : key);
    }

    @Override
    public AnalyticsCache.Figures findCacheFigures() {
        return cache.figures();
    }

    private Instant since(int amount, ChronoUnit unit) {
        return clock.instant().minus(amount, unit);
    }

    /** A missing or non-positive value takes the default; a value above the maximum is brought down to it. */
    private static int clamp(int value, int fallback, int max) {
        return value <= 0 ? fallback : Math.min(value, max);
    }

    /** Percent change against the period before; with nothing before, any activity counts as +100. */
    private static int delta(long current, long previous) {
        if (previous == 0) return current > 0 ? 100 : 0;
        return (int) Math.round((current - previous) * 100.0 / previous);
    }
}
