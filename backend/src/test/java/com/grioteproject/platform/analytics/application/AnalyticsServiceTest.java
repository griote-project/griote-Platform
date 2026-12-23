package com.grioteproject.platform.analytics.application;

import com.grioteproject.platform.analytics.domain.model.DayCount;
import com.grioteproject.platform.analytics.domain.model.EntityCount;
import com.grioteproject.platform.analytics.domain.model.EntityType;
import com.grioteproject.platform.analytics.domain.model.ErrorCounts;
import com.grioteproject.platform.analytics.domain.model.EventOverview;
import com.grioteproject.platform.analytics.domain.model.EventType;
import com.grioteproject.platform.analytics.domain.port.AnalyticsReport;
import com.grioteproject.platform.content.application.ContentStatistics;
import com.grioteproject.platform.depot.application.DepotStatistics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class AnalyticsServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

    private final AnalyticsReport report = mock(AnalyticsReport.class);
    private final DepotStatistics depots = mock(DepotStatistics.class);
    private final ContentStatistics articles = mock(ContentStatistics.class);
    private final MapCache cache = new MapCache();
    private final AnalyticsService service = new AnalyticsServiceImpl(report, cache, depots, articles,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("the overview compares each figure with the period before, in percent")
    void overviewDeltas() {
        when(report.overview(NOW)).thenReturn(new EventOverview(150, 100, 12, 3, 0, 900, 2));

        OverviewKpis kpis = service.findOverview();

        assertThat(kpis.downloads24h()).isEqualTo(150);
        assertThat(kpis.downloads24hDelta()).isEqualTo(50);
        assertThat(kpis.activeUsers24h()).isEqualTo(12);
        assertThat(kpis.newSignups7d()).isEqualTo(3);
        assertThat(kpis.newSignups7dDelta()).isEqualTo(100);
        assertThat(kpis.totalEvents7d()).isEqualTo(900);
        assertThat(kpis.errorsCount1h()).isEqualTo(2);
    }

    @Test
    @DisplayName("no activity before and none now is a delta of zero; a drop is negative")
    void overviewEdges() {
        when(report.overview(NOW)).thenReturn(new EventOverview(0, 0, 0, 1, 4, 0, 0));

        OverviewKpis kpis = service.findOverview();

        assertThat(kpis.downloads24hDelta()).isZero();
        assertThat(kpis.newSignups7dDelta()).isEqualTo(-75);
    }

    @Test
    @DisplayName("a figure is computed once, then served from the cache, each with its own lifetime")
    void caches() {
        when(report.overview(NOW)).thenReturn(new EventOverview(1, 1, 1, 1, 1, 1, 1));

        service.findOverview();
        service.findOverview();

        verify(report, times(1)).overview(NOW);
        assertThat(cache.hits).isEqualTo(1);
        assertThat(cache.lifetimes.get("overview")).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    @DisplayName("the visitor and reading series read their own counts, with the same span rules as the others")
    void audienceSeries() {
        List<DayCount> visitors = List.of(new DayCount(LocalDate.parse("2026-05-30"), 12));
        List<DayCount> views = List.of(new DayCount(LocalDate.parse("2026-05-30"), 40));
        when(report.visitorsPerDay(org.mockito.ArgumentMatchers.any())).thenReturn(visitors);
        when(report.perDay(eq(EventType.VIEW), org.mockito.ArgumentMatchers.any())).thenReturn(views);

        assertThat(service.listVisitorSeries(0)).isEqualTo(visitors);
        assertThat(service.listViewSeries(9999)).isEqualTo(views);

        verify(report).visitorsPerDay(NOW.minus(Duration.ofDays(30)));
        verify(report).perDay(EventType.VIEW, NOW.minus(Duration.ofDays(365)));
        assertThat(cache.values).containsKeys("visitor_series_30", "view_series_365");
    }

    @Test
    @DisplayName("a series covers the asked number of days, 30 by default, 365 at most; each span has its own cache key")
    void seriesSpan() {
        List<DayCount> days = List.of(new DayCount(LocalDate.parse("2026-05-30"), 4));
        when(report.perDay(eq(EventType.DOWNLOAD), org.mockito.ArgumentMatchers.any())).thenReturn(days);

        assertThat(service.listDownloadSeries(0)).isEqualTo(days);
        service.listDownloadSeries(9999);
        service.listDownloadSeries(7);

        verify(report).perDay(EventType.DOWNLOAD, NOW.minus(Duration.ofDays(30)));
        verify(report).perDay(EventType.DOWNLOAD, NOW.minus(Duration.ofDays(365)));
        verify(report).perDay(EventType.DOWNLOAD, NOW.minus(Duration.ofDays(7)));
        assertThat(cache.values).containsKeys("download_series_30", "download_series_365", "download_series_7");
    }

    @Test
    @DisplayName("activity and sign-up series ask for every event and for sign-ups")
    void otherSeries() {
        service.listActivitySeries(7);
        service.listSignupSeries(7);

        verify(report).perDay(null, NOW.minus(Duration.ofDays(7)));
        verify(report).perDay(EventType.SIGNUP, NOW.minus(Duration.ofDays(7)));
    }

    @Test
    @DisplayName("the top depots carry their titles, skip depots deleted since, and keep the asked size")
    void topDepots() {
        when(report.topEntities(eq(EventType.DOWNLOAD), eq(EntityType.DEPOT), eq(NOW.minus(Duration.ofDays(30))), eq(4)))
                .thenReturn(List.of(new EntityCount(1L, 9, 4), new EntityCount(2L, 7, 3), new EntityCount(3L, 5, 2), new EntityCount(4L, 1, 1)));
        when(depots.titles(List.of(1L, 2L, 3L, 4L))).thenReturn(Map.of(1L, "Un", 3L, "Trois", 4L, "Quatre"));

        List<TopDepot> top = service.listTopDepots(2, 30);

        assertThat(top).containsExactly(new TopDepot(1L, "Un", 9, 4), new TopDepot(3L, "Trois", 5, 2));
    }

    @Test
    @DisplayName("the top articles carry their titles and view counts")
    void topArticles() {
        when(report.topEntities(eq(EventType.VIEW), eq(EntityType.ARTICLE), eq(NOW.minus(Duration.ofDays(7))), anyInt()))
                .thenReturn(List.of(new EntityCount(5L, 12, 6)));
        when(articles.articleTitles(List.of(5L))).thenReturn(Map.of(5L, "Un article"));

        assertThat(service.listTopArticles(10, 7)).containsExactly(new TopArticle(5L, "Un article", 12));
    }

    @Test
    @DisplayName("the error rate is the share of failed requests with two decimals, and zero when there were no requests")
    void errorRate() {
        when(report.errors(NOW.minus(Duration.ofHours(24)))).thenReturn(new ErrorCounts(1, 1, 3));
        when(report.errors(NOW.minus(Duration.ofHours(1)))).thenReturn(new ErrorCounts(0, 0, 0));

        ErrorSummary day = service.findErrorRate(0);
        ErrorSummary hour = service.findErrorRate(1);

        assertThat(day).isEqualTo(new ErrorSummary(1, 1, 3, 33.33));
        assertThat(hour).isEqualTo(new ErrorSummary(0, 0, 0, 0));
    }

    @Test
    @DisplayName("recent errors are limited to 200 rows")
    void recentErrors() {
        service.listRecentErrors(100_000);

        verify(report).recentFailures(200);
    }

    @Test
    @DisplayName("flushing forgets one figure or all of them, and blank means all")
    void flush() {
        when(report.overview(NOW)).thenReturn(new EventOverview(1, 1, 1, 1, 1, 1, 1));
        service.findOverview();

        service.flushCache("overview");
        assertThat(cache.flushed).isEqualTo("overview");
        assertThat(cache.values).isEmpty();

        service.flushCache(" ");
        assertThat(cache.flushed).isEqualTo("all");
        assertThat(service.findCacheFigures().misses()).isEqualTo(1);
        verifyNoMoreInteractions(articles);
    }
}
