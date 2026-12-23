package com.grioteproject.platform.analytics.api;

import com.grioteproject.platform.analytics.application.AnalyticsService;
import com.grioteproject.platform.analytics.application.ErrorSummary;
import com.grioteproject.platform.analytics.application.NamedCount;
import com.grioteproject.platform.analytics.application.OverviewKpis;
import com.grioteproject.platform.analytics.application.PlatformDashboard;
import com.grioteproject.platform.analytics.application.RankedDepot;
import com.grioteproject.platform.analytics.application.StatsService;
import com.grioteproject.platform.analytics.application.TopDepot;
import com.grioteproject.platform.analytics.application.TrendPoint;
import com.grioteproject.platform.analytics.application.VerificationRate;
import com.grioteproject.platform.analytics.domain.model.CountryActivity;
import com.grioteproject.platform.analytics.domain.model.DayCount;
import com.grioteproject.platform.analytics.domain.model.RequestFailure;
import com.grioteproject.platform.analytics.domain.port.AnalyticsCache;
import com.grioteproject.platform.shared.exception.GlobalExceptionHandler;
import com.grioteproject.platform.shared.security.JwtConfig;
import com.grioteproject.platform.shared.security.JwtRoleConverter;
import com.grioteproject.platform.shared.security.SecurityConfig;
import com.grioteproject.platform.shared.security.SecurityErrorWriter;
import com.grioteproject.platform.shared.stats.TrendPeriod;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AnalyticsController.class, StatsController.class})
@Import({SecurityConfig.class, JwtConfig.class, JwtRoleConverter.class, SecurityErrorWriter.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789")
class AnalyticsApiTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AnalyticsService analytics;
    @MockitoBean
    private StatsService stats;

    private static RequestPostProcessor member() {
        return jwt().jwt(token -> token.subject("3").claim("role", "USER")).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject("1").claim("role", "ADMIN")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("every dashboard and stats route refuses visitors with 401 and members with 403")
    void adminOnly() throws Exception {
        List<String> routes = List.of("/api/analytics/overview", "/api/analytics/series/downloads", "/api/analytics/geography",
                "/api/analytics/errors/recent", "/api/analytics/funnel", "/api/analytics/cache/stats", "/api/stats/dashboard",
                "/api/stats/total-users", "/api/stats/depots/by-tag", "/api/users/total-users", "/api/users/verified-users",
                "/api/depots/stats/total-depots", "/api/depots/stats/total-documents");
        for (String route : routes) {
            mvc.perform(get(route)).andExpect(status().isUnauthorized());
            mvc.perform(get(route).with(member())).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/analytics/cache/flush")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/analytics/cache/flush").with(member())).andExpect(status().isForbidden());
        verifyNoInteractions(analytics, stats);
    }

    @Test
    @DisplayName("the visitor and reading series answer admins with one point per day")
    void audienceSeries() throws Exception {
        when(analytics.listVisitorSeries(30)).thenReturn(List.of(new DayCount(LocalDate.parse("2026-05-30"), 12)));
        when(analytics.listViewSeries(30)).thenReturn(List.of(new DayCount(LocalDate.parse("2026-05-30"), 40)));

        mvc.perform(get("/api/analytics/series/visitors").param("days", "30").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].count").value(12));
        mvc.perform(get("/api/analytics/series/views").param("days", "30").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].count").value(40));
        mvc.perform(get("/api/analytics/series/visitors").with(member())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("the overview keeps its camelCase figures")
    void overview() throws Exception {
        when(analytics.findOverview()).thenReturn(new OverviewKpis(10, 25, 4, 3, -50, 99, 1));

        mvc.perform(get("/api/analytics/overview").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloads24h").value(10))
                .andExpect(jsonPath("$.downloads24hDelta").value(25))
                .andExpect(jsonPath("$.activeUsers24h").value(4))
                .andExpect(jsonPath("$.newSignups7dDelta").value(-50))
                .andExpect(jsonPath("$.totalEvents7d").value(99))
                .andExpect(jsonPath("$.errorsCount1h").value(1));
    }

    @Test
    @DisplayName("a series is a list of days as ISO dates, and the span reaches the service")
    void series() throws Exception {
        when(analytics.listDownloadSeries(7)).thenReturn(List.of(new DayCount(LocalDate.parse("2026-06-09"), 4)));

        mvc.perform(get("/api/analytics/series/downloads?days=7").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].day").value("2026-06-09"))
                .andExpect(jsonPath("$[0].count").value(4));
    }

    @Test
    @DisplayName("a span that is not a number is a 400")
    void badSpan() throws Exception {
        mvc.perform(get("/api/analytics/series/downloads?days=abc").with(admin())).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("geography, rankings and errors have the snake_case rows of the frontend")
    void rows() throws Exception {
        when(analytics.listGeography(0)).thenReturn(List.of(new CountryActivity("FR", 9, 2, 3)));
        when(analytics.listTopDepots(0, 0)).thenReturn(List.of(new TopDepot(5L, "Un dépôt", 7, 4)));
        when(analytics.findErrorRate(0)).thenReturn(new ErrorSummary(1, 3, 30, 10.0));
        when(analytics.listRecentErrors(0)).thenReturn(List.of(
                new RequestFailure(Instant.parse("2026-06-10T10:00:00Z"), "/api/depots/9", "GET", 404, 12, "1.1.1.1", "FR")));

        mvc.perform(get("/api/analytics/geography").with(admin()))
                .andExpect(jsonPath("$[0].country_code").value("FR"))
                .andExpect(jsonPath("$[0].total_events").value(9))
                .andExpect(jsonPath("$[0].unique_users").value(2))
                .andExpect(jsonPath("$[0].unique_ips").value(3));
        mvc.perform(get("/api/analytics/top/depots").with(admin()))
                .andExpect(jsonPath("$[0].depot_id").value(5))
                .andExpect(jsonPath("$[0].download_count").value(7))
                .andExpect(jsonPath("$[0].unique_downloaders").value(4));
        mvc.perform(get("/api/analytics/errors/rate").with(admin()))
                .andExpect(jsonPath("$.http_errors").value(3))
                .andExpect(jsonPath("$.error_rate").value(10.0));
        mvc.perform(get("/api/analytics/errors/recent").with(admin()))
                .andExpect(jsonPath("$[0].status_code").value("404"))
                .andExpect(jsonPath("$[0].response_ms").value("12"))
                .andExpect(jsonPath("$[0].ip_address").value("1.1.1.1"));
    }

    @Test
    @DisplayName("flushing answers what was flushed: the key, or all")
    void flush() throws Exception {
        mvc.perform(post("/api/analytics/cache/flush").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.flushed").value("all"));
        mvc.perform(post("/api/analytics/cache/flush?key=overview").with(admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.flushed").value("overview"));

        verify(analytics).flushCache(null);
        verify(analytics).flushCache("overview");
    }

    @Test
    @DisplayName("the cache stats keep the fields of the interface")
    void cacheStats() throws Exception {
        when(analytics.findCacheFigures()).thenReturn(new AnalyticsCache.Figures(5, 2, 3, 40));

        mvc.perform(get("/api/analytics/cache/stats").with(admin()))
                .andExpect(jsonPath("$.hits").value(5))
                .andExpect(jsonPath("$.misses").value(2))
                .andExpect(jsonPath("$.keys").value(3))
                .andExpect(jsonPath("$.ksize").value(40))
                .andExpect(jsonPath("$.vsize").value(0));
    }

    @Test
    @DisplayName("each total answers under every route the frontend has used")
    void totals() throws Exception {
        when(stats.findTotalUsers()).thenReturn(12L);
        when(stats.findVerifiedUsers()).thenReturn(8L);
        when(stats.findTotalDepots()).thenReturn(5L);
        when(stats.findTotalDocuments()).thenReturn(9L);

        for (String route : List.of("/api/stats/total-users", "/api/users/total-users")) {
            mvc.perform(get(route).with(admin())).andExpect(jsonPath("$.totalUsers").value(12));
        }
        for (String route : List.of("/api/stats/verified-users", "/api/users/verified-users")) {
            mvc.perform(get(route).with(admin())).andExpect(jsonPath("$.verifiedUsers").value(8));
        }
        for (String route : List.of("/api/stats/total-depots", "/api/users/total-depots", "/api/depots/stats/total-depots")) {
            mvc.perform(get(route).with(admin())).andExpect(jsonPath("$.totalDepots").value(5));
        }
        for (String route : List.of("/api/stats/total-documents", "/api/users/total-documents", "/api/depots/stats/total-documents")) {
            mvc.perform(get(route).with(admin())).andExpect(jsonPath("$.totalDocuments").value(9));
        }
    }

    @Test
    @DisplayName("a trend takes a period, defaulting to day, and refuses an unknown one")
    void trend() throws Exception {
        when(stats.findRegistrationTrend(TrendPeriod.WEEK, 90)).thenReturn(List.of(new TrendPoint("2026-20", 3)));

        mvc.perform(get("/api/stats/users/registrations?period=week&days=90").with(admin()))
                .andExpect(jsonPath("$.trend[0].date").value("2026-20"))
                .andExpect(jsonPath("$.trend[0].count").value(3));
        mvc.perform(get("/api/stats/depots/creations").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/api/stats/depots/creations?period=year").with(admin())).andExpect(status().isBadRequest());
        verify(stats).findDepotCreationTrend(TrendPeriod.DAY, 0);
    }

    @Test
    @DisplayName("breakdowns name their ids as the frontend expects: category_id, tag_id, status, role")
    void breakdowns() throws Exception {
        when(stats.listDepotsByCategory()).thenReturn(List.of(new NamedCount(2L, "Histoire", 4), new NamedCount(null, "Sans catégorie", 1)));
        when(stats.listDepotsByTag()).thenReturn(List.of(new NamedCount(3L, "Afrique", 2)));
        when(stats.listDepotsByStatus()).thenReturn(List.of(new NamedCount(null, "PUBLISHED", 6)));
        when(stats.listUsersByRole()).thenReturn(List.of(new NamedCount(null, "USER", 9)));
        when(stats.findVerificationRate()).thenReturn(new VerificationRate(9, 6, 67));

        mvc.perform(get("/api/stats/depots/by-category").with(admin()))
                .andExpect(jsonPath("$.categories[0].category_id").value(2))
                .andExpect(jsonPath("$.categories[0].name").value("Histoire"))
                .andExpect(jsonPath("$.categories[1].category_id").doesNotExist());
        mvc.perform(get("/api/stats/depots/by-tag").with(admin())).andExpect(jsonPath("$.tags[0].tag_id").value(3));
        mvc.perform(get("/api/stats/depots/by-status").with(admin())).andExpect(jsonPath("$.statuses[0].status").value("PUBLISHED"));
        mvc.perform(get("/api/stats/users/by-role").with(admin())).andExpect(jsonPath("$.roles[0].role").value("USER"));
        mvc.perform(get("/api/stats/users/verification-rate").with(admin()))
                .andExpect(jsonPath("$.totalUsers").value(9))
                .andExpect(jsonPath("$.verifiedUsers").value(6))
                .andExpect(jsonPath("$.verificationRate").value(67));
    }

    @Test
    @DisplayName("the dashboard gathers the totals, breakdowns and rankings in one answer")
    void dashboard() throws Exception {
        RankedDepot depot = new RankedDepot(5L, "Un dépôt", 10, 4, "Histoire", Instant.parse("2026-01-01T00:00:00Z"));
        when(stats.findDashboard()).thenReturn(new PlatformDashboard(9, 5, 12,
                List.of(new NamedCount(2L, "Histoire", 4)), List.of(new NamedCount(null, "PUBLISHED", 3)),
                List.of(new NamedCount(null, "USER", 9)), new VerificationRate(9, 6, 67), List.of(depot), List.of(depot)));

        mvc.perform(get("/api/stats/dashboard").with(admin()))
                .andExpect(jsonPath("$.totalUsers").value(9))
                .andExpect(jsonPath("$.totalDepots").value(5))
                .andExpect(jsonPath("$.totalDocuments").value(12))
                .andExpect(jsonPath("$.verificationRate").value(67))
                .andExpect(jsonPath("$.verifiedUsers").value(6))
                .andExpect(jsonPath("$.categories[0].category_id").value(2))
                .andExpect(jsonPath("$.topViewedDepots[0].depot_id").value(5))
                .andExpect(jsonPath("$.topViewedDepots[0].category").value("Histoire"))
                .andExpect(jsonPath("$.topDownloadedDepots[0].download_count").value(4));
    }
}
