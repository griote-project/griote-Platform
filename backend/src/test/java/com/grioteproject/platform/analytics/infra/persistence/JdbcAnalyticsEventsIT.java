package com.grioteproject.platform.analytics.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.analytics.domain.model.AnalyticsEvent;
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
import com.grioteproject.platform.analytics.domain.model.Origin;
import com.grioteproject.platform.analytics.domain.model.RequestFailure;
import com.grioteproject.platform.analytics.domain.port.AnalyticsEventStore;
import com.grioteproject.platform.analytics.domain.port.AnalyticsReport;
import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class JdbcAnalyticsEventsIT extends PostgresIT {

    private static final Instant NOW = Instant.parse("2026-06-10T12:30:00Z");

    @Autowired
    private AnalyticsEventStore store;
    @Autowired
    private AnalyticsReport report;
    @Autowired
    private AccountStore accounts;
    @Autowired
    private JdbcClient jdbc;

    /** A suite that calls the running API commits the events it causes; the rollback puts them back. */
    @BeforeEach
    void startWithoutEvents() {
        jdbc.sql("DELETE FROM analytics_events").update();
    }

    private Long account(String email) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("A").lastName("B").build()).getId();
    }

    /** Appends an event, then dates it: the table stamps rows with the time of insertion. */
    private void event(AnalyticsEvent event, Instant at) {
        store.append(event);
        jdbc.sql("UPDATE analytics_events SET created_at = :at WHERE id = (SELECT max(id) FROM analytics_events)")
                .param("at", at.atOffset(java.time.ZoneOffset.UTC)).update();
    }

    private static Origin origin(String ip, String country) {
        return new Origin(ip, country, "agent");
    }

    private AnalyticsEvent simple(EventType type, Long account, Origin origin) {
        return AnalyticsEvent.of(type, account, origin);
    }

    private AnalyticsEvent request(Long account, int status, int millis, String path) {
        return AnalyticsEvent.of(EventType.API_REQUEST, account, origin("10.0.0.1", "FR"))
                .with(Map.of("method", "GET", "path", path, "status_code", status, "response_ms", millis));
    }

    @Test
    @DisplayName("old events lose their address and browser and stay counted")
    void eraseAddresses() {
        event(simple(EventType.VIEW, null, origin("10.0.0.1", "FR")), NOW.minus(Duration.ofDays(91)));
        event(simple(EventType.VIEW, null, origin("10.0.0.2", "SN")), NOW.minus(Duration.ofDays(1)));

        int erased = store.eraseAddressesBefore(NOW.minus(Duration.ofDays(90)));

        assertThat(erased).isEqualTo(1);
        assertThat(jdbc.sql("SELECT coalesce(ip_address, '-') || ' ' || coalesce(user_agent, '-') || ' ' || country_code "
                + "FROM analytics_events ORDER BY created_at").query(String.class).list())
                .containsExactly("- - FR", "10.0.0.2 agent SN");
    }

    @Test
    @DisplayName("an event is stored with every field, its metadata as JSON, and values too long for their column cut")
    void append() {
        Long awa = account("awa@example.com");
        store.append(AnalyticsEvent.of(EventType.DOWNLOAD, awa, new Origin("2001:db8::1", "fr", "x".repeat(900)))
                .about(EntityType.DEPOT, 42L).with(Map.of("document_id", 7)));
        store.append(AnalyticsEvent.of(EventType.VIEW, null, Origin.unknown()));

        Map<String, Object> row = jdbc.sql("SELECT * FROM analytics_events ORDER BY id LIMIT 1").query().singleRow();
        assertThat(row).containsEntry("event_type", "download").containsEntry("entity_type", "depot")
                .containsEntry("entity_id", 42L).containsEntry("account_id", awa).containsEntry("ip_address", "2001:db8::1")
                .containsEntry("country_code", "FR");
        assertThat((String) row.get("user_agent")).hasSize(500);
        assertThat(row.get("metadata").toString()).contains("\"document_id\"").contains("7");
        assertThat(jdbc.sql("SELECT count(*) FROM analytics_events WHERE account_id IS NULL AND country_code IS NULL")
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    @DisplayName("deleting an account keeps its events, without the account")
    void accountDeletion() {
        Long awa = account("awa@example.com");
        store.append(simple(EventType.LOGIN, awa, Origin.unknown()));

        accounts.delete(awa);

        assertThat(jdbc.sql("SELECT count(*) FROM analytics_events WHERE event_type = 'login' AND account_id IS NULL")
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    @DisplayName("the overview counts the last day, the day before, signups, active accounts, events and server errors in one query")
    void overview() {
        Long awa = account("awa@example.com");
        Long kofi = account("kofi@example.com");
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)), NOW.minus(Duration.ofHours(2)));
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.2", null)), NOW.minus(Duration.ofHours(23)));
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.3", null)), NOW.minus(Duration.ofHours(30)));
        event(simple(EventType.SIGNUP, awa, Origin.unknown()), NOW.minus(Duration.ofDays(2)));
        event(simple(EventType.SIGNUP, kofi, Origin.unknown()), NOW.minus(Duration.ofDays(9)));
        event(simple(EventType.LOGIN, awa, Origin.unknown()), NOW.minus(Duration.ofHours(1)));
        event(request(kofi, 500, 20, "/api/depots"), NOW.minus(Duration.ofMinutes(30)));
        event(request(kofi, 404, 20, "/api/depots/9"), NOW.minus(Duration.ofMinutes(20)));
        event(request(null, 500, 20, "/api/depots"), NOW.minus(Duration.ofHours(3)));
        event(simple(EventType.VIEW, null, Origin.unknown()), NOW.minus(Duration.ofDays(20)));

        EventOverview overview = report.overview(NOW);

        assertThat(overview.downloadsLast24h()).isEqualTo(2);
        assertThat(overview.downloadsPrevious24h()).isEqualTo(1);
        assertThat(overview.activeAccountsLast24h()).isEqualTo(2);
        assertThat(overview.signupsLast7d()).isEqualTo(1);
        assertThat(overview.signupsPrevious7d()).isEqualTo(1);
        assertThat(overview.eventsLast7d()).isEqualTo(8);
        assertThat(overview.serverErrorsLastHour()).isEqualTo(1);
    }

    @Test
    @DisplayName("an overview of an empty table is all zeros")
    void emptyOverview() {
        assertThat(report.overview(NOW)).isEqualTo(new EventOverview(0, 0, 0, 0, 0, 0, 0));
    }

    @Test
    @DisplayName("events are counted per UTC day, of one type or of all, from the given instant")
    void perDay() {
        event(simple(EventType.DOWNLOAD, null, Origin.unknown()), Instant.parse("2026-06-08T23:59:00Z"));
        event(simple(EventType.DOWNLOAD, null, Origin.unknown()), Instant.parse("2026-06-09T00:01:00Z"));
        event(simple(EventType.DOWNLOAD, null, Origin.unknown()), Instant.parse("2026-06-09T18:00:00Z"));
        event(simple(EventType.VIEW, null, Origin.unknown()), Instant.parse("2026-06-09T19:00:00Z"));
        event(simple(EventType.DOWNLOAD, null, Origin.unknown()), Instant.parse("2026-05-01T10:00:00Z"));
        Instant since = Instant.parse("2026-06-01T00:00:00Z");

        assertThat(report.perDay(EventType.DOWNLOAD, since)).containsExactly(
                new DayCount(LocalDate.parse("2026-06-08"), 1), new DayCount(LocalDate.parse("2026-06-09"), 2));
        assertThat(report.perDay(null, since)).containsExactly(
                new DayCount(LocalDate.parse("2026-06-08"), 1), new DayCount(LocalDate.parse("2026-06-09"), 3));
    }

    @Test
    @DisplayName("the activity of all types leaves the API requests out: they are what every page costs, not what a person did")
    void activityIgnoresApiRequests() {
        event(simple(EventType.VIEW, null, origin("1.1.1.1", "FR")), Instant.parse("2026-06-09T10:00:00Z"));
        for (int i = 0; i < 5; i++) event(request(null, 200, 10, "/api/categories"), Instant.parse("2026-06-09T10:00:00Z"));

        assertThat(report.perDay(null, Instant.parse("2026-06-01T00:00:00Z")))
                .containsExactly(new DayCount(LocalDate.parse("2026-06-09"), 1));
        assertThat(report.perDay(EventType.API_REQUEST, Instant.parse("2026-06-01T00:00:00Z")))
                .containsExactly(new DayCount(LocalDate.parse("2026-06-09"), 5));
    }

    @Test
    @DisplayName("visitors are counted once a day, by account or by address, and crawlers and probes are not people")
    void visitorsPerDay() {
        Long awa = account("awa@example.com");
        Instant morning = Instant.parse("2026-06-09T08:00:00Z");
        event(request(awa, 200, 10, "/api/site"), morning);
        event(simple(EventType.VIEW, awa, origin("1.1.1.1", "FR")), morning.plusSeconds(60));
        event(request(null, 200, 10, "/api/site"), morning);
        event(request(null, 200, 10, "/api/categories"), morning.plusSeconds(5));
        event(simple(EventType.VIEW, null, new Origin("2.2.2.2", "CM", "Mozilla/5.0 (Linux; Android 14)")), morning);
        event(simple(EventType.VIEW, null, new Origin("3.3.3.3", "US", "Googlebot/2.1 (+http://www.google.com/bot.html)")), morning);
        event(simple(EventType.VIEW, null, new Origin("4.4.4.4", "US", "Blackbox Exporter/0.25")), morning);
        event(simple(EventType.VIEW, null, new Origin("2.2.2.2", "CM", "Mozilla/5.0 (Linux; Android 14)")), Instant.parse("2026-06-10T09:00:00Z"));
        event(simple(EventType.VIEW, null, Origin.unknown()), morning);

        assertThat(report.visitorsPerDay(Instant.parse("2026-06-01T00:00:00Z"))).containsExactly(
                new DayCount(LocalDate.parse("2026-06-09"), 3), new DayCount(LocalDate.parse("2026-06-10"), 1));
    }

    @Test
    @DisplayName("countries are ranked by events with their distinct accounts and addresses; unknown countries are left out")
    void countries() {
        Long awa = account("awa@example.com");
        event(simple(EventType.VIEW, awa, origin("1.1.1.1", "FR")), NOW.minus(Duration.ofHours(1)));
        event(simple(EventType.VIEW, awa, origin("1.1.1.1", "FR")), NOW.minus(Duration.ofHours(1)));
        event(simple(EventType.VIEW, null, origin("1.1.1.2", "FR")), NOW.minus(Duration.ofHours(1)));
        event(simple(EventType.VIEW, null, origin("2.2.2.2", "CM")), NOW.minus(Duration.ofHours(1)));
        event(simple(EventType.VIEW, null, origin("3.3.3.3", null)), NOW.minus(Duration.ofHours(1)));

        List<CountryActivity> countries = report.countries(NOW.minus(Duration.ofDays(1)), 60);

        assertThat(countries).containsExactly(new CountryActivity("FR", 3, 1, 2), new CountryActivity("CM", 1, 0, 1));
        assertThat(report.countries(NOW.minus(Duration.ofDays(1)), 1)).hasSize(1);
    }

    @Test
    @DisplayName("countries are ranked by visitors, count actions apart from API requests, and ignore crawlers")
    void countriesCountPeople() {
        Instant at = NOW.minus(Duration.ofHours(1));
        // Cameroon: two people, who read once each. France: one person whose browser asked the API a hundred times.
        event(simple(EventType.VIEW, null, origin("2.2.2.1", "CM")), at);
        event(simple(EventType.VIEW, null, origin("2.2.2.2", "CM")), at);
        for (int i = 0; i < 100; i++) event(AnalyticsEvent.of(EventType.API_REQUEST, null, origin("1.1.1.1", "FR")), at);
        event(simple(EventType.VIEW, null, new Origin("9.9.9.9", "FR", "Googlebot/2.1")), at);

        assertThat(report.countries(NOW.minus(Duration.ofDays(1)), 60))
                .containsExactly(new CountryActivity("CM", 2, 0, 2), new CountryActivity("FR", 0, 0, 1));
    }

    @Test
    @DisplayName("the top contents count one kind of event on one kind of content, with distinct visitors, most first")
    void topEntities() {
        Long awa = account("awa@example.com");
        Instant at = NOW.minus(Duration.ofHours(1));
        for (String ip : List.of("1.1.1.1", "1.1.1.1", "1.1.1.2")) {
            event(simple(EventType.DOWNLOAD, null, origin(ip, null)).about(EntityType.DEPOT, 5L), at);
        }
        event(simple(EventType.DOWNLOAD, awa, origin("1.1.1.1", null)).about(EntityType.DEPOT, 5L), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)).about(EntityType.DEPOT, 6L), at);
        event(simple(EventType.VIEW, null, origin("1.1.1.1", null)).about(EntityType.DEPOT, 6L), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)).about(EntityType.ARTICLE, 6L), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)).about(EntityType.DEPOT, 7L), NOW.minus(Duration.ofDays(60)));

        List<EntityCount> top = report.topEntities(EventType.DOWNLOAD, EntityType.DEPOT, NOW.minus(Duration.ofDays(30)), 10);

        assertThat(top).containsExactly(new EntityCount(5L, 4, 3), new EntityCount(6L, 1, 1));
        assertThat(report.topEntities(EventType.DOWNLOAD, EntityType.DEPOT, NOW.minus(Duration.ofDays(30)), 1)).hasSize(1);
    }

    @Test
    @DisplayName("the heatmap counts visitors present per weekday (0 is Sunday) and UTC hour, one person once an hour")
    void heatmap() {
        event(simple(EventType.VIEW, null, origin("1.1.1.1", null)), Instant.parse("2026-06-07T14:05:00Z"));
        event(simple(EventType.VIEW, null, origin("1.1.1.1", null)), Instant.parse("2026-06-07T14:55:00Z"));
        event(simple(EventType.VIEW, null, origin("1.1.1.2", null)), Instant.parse("2026-06-07T14:56:00Z"));
        event(simple(EventType.VIEW, null, origin("1.1.1.1", null)), Instant.parse("2026-06-08T09:00:00Z"));

        assertThat(report.heatmap(Instant.parse("2026-06-01T00:00:00Z"))).containsExactly(new HeatCell(0, 14, 2), new HeatCell(1, 9, 1));
    }

    @Test
    @DisplayName("latency percentiles are computed per hour from API requests that carry a response time")
    void latency() {
        for (int millis : new int[]{10, 20, 30, 40, 50}) {
            event(request(null, 200, millis, "/api/depots"), Instant.parse("2026-06-10T10:15:00Z"));
        }
        event(request(null, 200, 100, "/api/depots"), Instant.parse("2026-06-10T11:15:00Z"));
        event(simple(EventType.VIEW, null, Origin.unknown()), Instant.parse("2026-06-10T11:20:00Z"));

        List<HourLatency> hours = report.latency(Instant.parse("2026-06-10T00:00:00Z"));

        assertThat(hours).hasSize(2);
        assertThat(hours.get(0).hour()).isEqualTo(Instant.parse("2026-06-10T10:00:00Z"));
        assertThat(hours.get(0).p50()).isEqualTo(30.0);
        assertThat(hours.get(0).requests()).isEqualTo(5);
        assertThat(hours.get(1).p99()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("errors separate server errors from every failure, and recent failures list the latest first")
    void errors() {
        event(request(null, 200, 5, "/api/depots"), NOW.minus(Duration.ofHours(1)));
        event(request(null, 404, 6, "/api/depots/9"), NOW.minus(Duration.ofMinutes(40)));
        event(request(null, 500, 7, "/api/articles"), NOW.minus(Duration.ofMinutes(10)));
        event(request(null, 500, 7, "/api/old"), NOW.minus(Duration.ofDays(3)));

        assertThat(report.errors(NOW.minus(Duration.ofHours(24)))).isEqualTo(new ErrorCounts(1, 2, 3));
        List<RequestFailure> failures = report.recentFailures(10);
        assertThat(failures).extracting(RequestFailure::path).containsExactly("/api/articles", "/api/depots/9", "/api/old");
        assertThat(failures.get(0).statusCode()).isEqualTo(500);
        assertThat(failures.get(0).responseMs()).isEqualTo(7);
        assertThat(failures.get(0).countryCode()).isEqualTo("FR");
        assertThat(report.recentFailures(1)).hasSize(1);
    }

    @Test
    @DisplayName("the funnel counts distinct accounts per step, and distinct visitors for downloads")
    void funnel() {
        Long awa = account("awa@example.com");
        Long kofi = account("kofi@example.com");
        Instant at = NOW.minus(Duration.ofDays(1));
        event(simple(EventType.SIGNUP, awa, Origin.unknown()), at);
        event(simple(EventType.SIGNUP, kofi, Origin.unknown()), at);
        event(simple(EventType.LOGIN, awa, Origin.unknown()), at);
        event(simple(EventType.LOGIN, awa, Origin.unknown()), at);
        event(simple(EventType.UPLOAD, awa, Origin.unknown()), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.1", null)), at);
        event(simple(EventType.DOWNLOAD, null, origin("1.1.1.2", null)), at);
        event(simple(EventType.SIGNUP, kofi, Origin.unknown()), NOW.minus(Duration.ofDays(90)));

        assertThat(report.funnel(NOW.minus(Duration.ofDays(30)))).isEqualTo(new Funnel(2, 1, 1, 2));
    }
}
