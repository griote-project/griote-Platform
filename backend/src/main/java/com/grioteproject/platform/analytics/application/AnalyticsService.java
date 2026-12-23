package com.grioteproject.platform.analytics.application;

import com.grioteproject.platform.analytics.domain.model.CountryActivity;
import com.grioteproject.platform.analytics.domain.model.DayCount;
import com.grioteproject.platform.analytics.domain.model.Funnel;
import com.grioteproject.platform.analytics.domain.model.HeatCell;
import com.grioteproject.platform.analytics.domain.model.HourLatency;
import com.grioteproject.platform.analytics.domain.model.RequestFailure;
import com.grioteproject.platform.analytics.domain.port.AnalyticsCache;

import java.util.List;

/**
 * The activity dashboard: figures computed from the events on demand and kept for a short time,
 * so a screen refreshing every few seconds does not run the same aggregate again and again.
 */
public interface AnalyticsService {

    OverviewKpis findOverview();

    List<DayCount> listDownloadSeries(int days);

    List<DayCount> listActivitySeries(int days);

    /** People seen per day, crawlers and probes left out. */
    List<DayCount> listVisitorSeries(int days);

    /** Readings of a thesis or an article per day. */
    List<DayCount> listViewSeries(int days);

    List<DayCount> listSignupSeries(int days);

    List<CountryActivity> listGeography(int days);

    List<TopDepot> listTopDepots(int limit, int days);

    List<TopArticle> listTopArticles(int limit, int days);

    List<HeatCell> listHeatmap(int days);

    List<HourLatency> listPerformance(int hours);

    ErrorSummary findErrorRate(int hours);

    List<RequestFailure> listRecentErrors(int limit);

    Funnel findFunnel();

    /** Forgets one figure, or all of them when the key is null. */
    void flushCache(String key);

    AnalyticsCache.Figures findCacheFigures();
}
