package com.grioteproject.platform.analytics.api;

import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.ArticleRow;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.CacheStats;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.Country;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.DayPoint;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.DepotRow;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.ErrorRate;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.Flushed;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.FunnelResponse;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.Heat;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.Latency;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.Overview;
import com.grioteproject.platform.analytics.api.dto.AnalyticsDtos.RecentError;
import com.grioteproject.platform.analytics.application.AnalyticsService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The activity dashboard of the back office. A missing or zero parameter means "the default
 * span"; the service brings every span back into its limits.
 */
@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {

    private final AnalyticsService analytics;

    AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/overview")
    public Overview overview() {
        return Overview.of(analytics.findOverview());
    }

    @GetMapping("/series/downloads")
    public List<DayPoint> downloads(@RequestParam(defaultValue = "0") int days) {
        return analytics.listDownloadSeries(days).stream().map(DayPoint::of).toList();
    }

    @GetMapping("/series/activity")
    public List<DayPoint> activity(@RequestParam(defaultValue = "0") int days) {
        return analytics.listActivitySeries(days).stream().map(DayPoint::of).toList();
    }

    @GetMapping("/series/visitors")
    public List<DayPoint> visitors(@RequestParam(defaultValue = "0") int days) {
        return analytics.listVisitorSeries(days).stream().map(DayPoint::of).toList();
    }

    @GetMapping("/series/views")
    public List<DayPoint> views(@RequestParam(defaultValue = "0") int days) {
        return analytics.listViewSeries(days).stream().map(DayPoint::of).toList();
    }

    @GetMapping("/series/signups")
    public List<DayPoint> signups(@RequestParam(defaultValue = "0") int days) {
        return analytics.listSignupSeries(days).stream().map(DayPoint::of).toList();
    }

    @GetMapping("/top/depots")
    public List<DepotRow> topDepots(@RequestParam(defaultValue = "0") int limit, @RequestParam(defaultValue = "0") int days) {
        return analytics.listTopDepots(limit, days).stream().map(DepotRow::of).toList();
    }

    @GetMapping("/top/articles")
    public List<ArticleRow> topArticles(@RequestParam(defaultValue = "0") int limit, @RequestParam(defaultValue = "0") int days) {
        return analytics.listTopArticles(limit, days).stream().map(ArticleRow::of).toList();
    }

    @GetMapping("/geography")
    public List<Country> geography(@RequestParam(defaultValue = "0") int days) {
        return analytics.listGeography(days).stream().map(Country::of).toList();
    }

    @GetMapping("/heatmap")
    public List<Heat> heatmap(@RequestParam(defaultValue = "0") int days) {
        return analytics.listHeatmap(days).stream().map(Heat::of).toList();
    }

    @GetMapping("/performance")
    public List<Latency> performance(@RequestParam(defaultValue = "0") int hours) {
        return analytics.listPerformance(hours).stream().map(Latency::of).toList();
    }

    @GetMapping("/errors/rate")
    public ErrorRate errorRate(@RequestParam(defaultValue = "0") int hours) {
        return ErrorRate.of(analytics.findErrorRate(hours));
    }

    @GetMapping("/errors/recent")
    public List<RecentError> recentErrors(@RequestParam(defaultValue = "0") int limit) {
        return analytics.listRecentErrors(limit).stream().map(RecentError::of).toList();
    }

    @GetMapping("/funnel")
    public FunnelResponse funnel() {
        return FunnelResponse.of(analytics.findFunnel());
    }

    /** Forgets one figure by its key, or every figure without one: the dashboard's refresh button. */
    @PostMapping("/cache/flush")
    public Flushed flush(@RequestParam(required = false) String key) {
        analytics.flushCache(key);
        return new Flushed(key == null || key.isBlank() ? "all" : key);
    }

    @GetMapping("/cache/stats")
    public CacheStats cacheStats() {
        return CacheStats.of(analytics.findCacheFigures());
    }
}
