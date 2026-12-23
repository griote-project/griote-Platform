package com.grioteproject.platform.analytics.infra.persistence;

import com.grioteproject.platform.analytics.domain.model.AnalyticsEvent;
import com.grioteproject.platform.analytics.domain.model.BotAgents;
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
import com.grioteproject.platform.analytics.domain.port.AnalyticsEventStore;
import com.grioteproject.platform.analytics.domain.port.AnalyticsReport;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;
import static com.grioteproject.platform.shared.persistence.JdbcValues.longOrNull;

/** Appends events and answers every dashboard question about them, in plain SQL on one table. */
@Component
class JdbcAnalyticsEvents implements AnalyticsEventStore, AnalyticsReport {

    private static final int IP_LENGTH = 45;
    private static final int USER_AGENT_LENGTH = 500;

    /** Who did it: the account when signed in, the address otherwise, so signed-out downloads still count as someone. */
    private static final String VISITOR = "coalesce(account_id::text, ip_address)";

    /** Leaves crawlers and probes out; an event without a browser name (erased, or none sent) is kept. */
    private static final String PEOPLE = "(user_agent IS NULL OR user_agent !~* :bots)";

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    JdbcAnalyticsEvents(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void append(AnalyticsEvent event) {
        jdbc.sql("""
                INSERT INTO analytics_events (event_type, entity_type, entity_id, account_id, ip_address, country_code,
                                              user_agent, metadata)
                VALUES (:type, :entityType, :entityId, :accountId, :ip, :country, :agent, CAST(:metadata AS jsonb))""")
                .param("type", event.type().code())
                .param("entityType", event.entityType() == null ? null : event.entityType().code())
                .param("entityId", event.entityId())
                .param("accountId", event.accountId())
                .param("ip", cut(event.origin().ip(), IP_LENGTH))
                .param("country", country(event.origin().countryCode()))
                .param("agent", cut(event.origin().userAgent(), USER_AGENT_LENGTH))
                .param("metadata", metadata(event))
                .update();
    }

    @Override
    public int eraseAddressesBefore(Instant cutoff) {
        // Served by analytics_events_address_idx.
        return jdbc.sql("UPDATE analytics_events SET ip_address = NULL, user_agent = NULL "
                        + "WHERE created_at < :cutoff AND (ip_address IS NOT NULL OR user_agent IS NOT NULL)")
                .param("cutoff", at(cutoff)).update();
    }

    private String metadata(AnalyticsEvent event) {
        try {
            return json.writeValueAsString(event.metadata());
        } catch (JsonProcessingException unwritable) {
            return "{}";
        }
    }

    private static String cut(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }

    /** The column is CHAR(2): anything else is not a country. */
    private static String country(String code) {
        return code != null && code.length() == 2 ? code.toUpperCase(java.util.Locale.ROOT) : null;
    }

    @Override
    public EventOverview overview(Instant now) {
        return jdbc.sql("""
                SELECT
                  count(*) FILTER (WHERE event_type = 'download' AND created_at >= t.now - INTERVAL '24 hours') AS downloads,
                  count(*) FILTER (WHERE event_type = 'download' AND created_at >= t.now - INTERVAL '48 hours'
                                     AND created_at < t.now - INTERVAL '24 hours') AS downloads_before,
                  count(DISTINCT account_id) FILTER (WHERE created_at >= t.now - INTERVAL '24 hours') AS active,
                  count(*) FILTER (WHERE event_type = 'signup' AND created_at >= t.now - INTERVAL '7 days') AS signups,
                  count(*) FILTER (WHERE event_type = 'signup' AND created_at >= t.now - INTERVAL '14 days'
                                     AND created_at < t.now - INTERVAL '7 days') AS signups_before,
                  count(*) FILTER (WHERE created_at >= t.now - INTERVAL '7 days') AS events,
                  count(*) FILTER (WHERE event_type = 'api_request' AND created_at >= t.now - INTERVAL '1 hour'
                                     AND (metadata->>'status_code')::int >= 500) AS errors
                FROM analytics_events, (SELECT CAST(:now AS timestamptz) AS now) t
                WHERE created_at >= t.now - INTERVAL '14 days' AND created_at <= t.now""")
                .param("now", at(now))
                .query((row, number) -> new EventOverview(row.getLong("downloads"), row.getLong("downloads_before"),
                        row.getLong("active"), row.getLong("signups"), row.getLong("signups_before"),
                        row.getLong("events"), row.getLong("errors"))).single();
    }

    @Override
    public List<DayCount> perDay(EventType type, Instant since) {
        String filter = type == null ? " AND event_type <> 'api_request'" : " AND event_type = :type";
        var statement = jdbc.sql("""
                SELECT cast(created_at AT TIME ZONE 'UTC' AS date) AS day, count(*) AS n
                FROM analytics_events WHERE created_at >= :since""" + filter + " GROUP BY day ORDER BY day")
                .param("since", at(since));
        if (type != null) statement = statement.param("type", type.code());
        return statement.query((row, number) -> new DayCount(row.getObject("day", LocalDate.class), row.getLong("n"))).list();
    }

    @Override
    public List<DayCount> visitorsPerDay(Instant since) {
        return jdbc.sql("SELECT cast(created_at AT TIME ZONE 'UTC' AS date) AS day, count(DISTINCT " + VISITOR + ") AS n "
                        + "FROM analytics_events WHERE created_at >= :since AND " + VISITOR + " IS NOT NULL AND " + PEOPLE
                        + " GROUP BY day ORDER BY day")
                .param("since", at(since)).param("bots", BotAgents.PATTERN)
                .query((row, number) -> new DayCount(row.getObject("day", LocalDate.class), row.getLong("n"))).list();
    }

    @Override
    public List<CountryActivity> countries(Instant since, int limit) {
        return jdbc.sql("SELECT country_code, count(*) FILTER (WHERE event_type <> 'api_request') AS total, "
                        + "count(DISTINCT account_id) AS accounts, count(DISTINCT " + VISITOR + ") AS visitors "
                        + "FROM analytics_events WHERE country_code IS NOT NULL AND created_at >= :since AND " + PEOPLE
                        + " GROUP BY country_code ORDER BY visitors DESC, total DESC, country_code LIMIT :limit")
                .param("since", at(since)).param("limit", limit).param("bots", BotAgents.PATTERN)
                .query((row, number) -> new CountryActivity(row.getString("country_code"), row.getLong("total"),
                        row.getLong("accounts"), row.getLong("visitors"))).list();
    }

    @Override
    public List<EntityCount> topEntities(EventType type, EntityType entity, Instant since, int limit) {
        return jdbc.sql("SELECT entity_id, count(*) AS n, count(DISTINCT " + VISITOR + ") AS visitors "
                        + "FROM analytics_events WHERE event_type = :type AND entity_type = :entity AND entity_id IS NOT NULL "
                        + "AND created_at >= :since GROUP BY entity_id ORDER BY n DESC, entity_id DESC LIMIT :limit")
                .param("type", type.code()).param("entity", entity.code()).param("since", at(since)).param("limit", limit)
                .query((row, number) -> new EntityCount(row.getLong("entity_id"), row.getLong("n"), row.getLong("visitors"))).list();
    }

    @Override
    public List<HeatCell> heatmap(Instant since) {
        return jdbc.sql("SELECT dow, hour, count(*) AS n FROM ("
                        + "SELECT DISTINCT extract(DOW FROM created_at AT TIME ZONE 'UTC')::int AS dow, "
                        + "extract(HOUR FROM created_at AT TIME ZONE 'UTC')::int AS hour, "
                        + "date_trunc('hour', created_at) AS slot, " + VISITOR + " AS who "
                        + "FROM analytics_events WHERE created_at >= :since AND " + VISITOR + " IS NOT NULL AND " + PEOPLE
                        + ") present GROUP BY dow, hour ORDER BY dow, hour")
                .param("since", at(since)).param("bots", BotAgents.PATTERN)
                .query((row, number) -> new HeatCell(row.getInt("dow"), row.getInt("hour"), row.getLong("n"))).list();
    }

    @Override
    public List<HourLatency> latency(Instant since) {
        return jdbc.sql("""
                SELECT date_trunc('hour', created_at AT TIME ZONE 'UTC') AS hour,
                       percentile_cont(0.50) WITHIN GROUP (ORDER BY (metadata->>'response_ms')::int) AS p50,
                       percentile_cont(0.95) WITHIN GROUP (ORDER BY (metadata->>'response_ms')::int) AS p95,
                       percentile_cont(0.99) WITHIN GROUP (ORDER BY (metadata->>'response_ms')::int) AS p99,
                       count(*) AS n
                FROM analytics_events
                WHERE event_type = 'api_request' AND metadata->>'response_ms' IS NOT NULL AND created_at >= :since
                GROUP BY hour ORDER BY hour""")
                .param("since", at(since))
                .query((row, number) -> new HourLatency(row.getObject("hour", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                        row.getDouble("p50"), row.getDouble("p95"), row.getDouble("p99"), row.getLong("n"))).list();
    }

    @Override
    public ErrorCounts errors(Instant since) {
        return jdbc.sql("""
                SELECT count(*) FILTER (WHERE (metadata->>'status_code')::int >= 500) AS server_errors,
                       count(*) FILTER (WHERE (metadata->>'status_code')::int >= 400) AS failures,
                       count(*) AS requests
                FROM analytics_events WHERE event_type = 'api_request' AND created_at >= :since""")
                .param("since", at(since))
                .query((row, number) -> new ErrorCounts(row.getLong("server_errors"), row.getLong("failures"),
                        row.getLong("requests"))).single();
    }

    @Override
    public List<RequestFailure> recentFailures(int limit) {
        return jdbc.sql("""
                SELECT created_at, metadata->>'path' AS path, metadata->>'method' AS method,
                       (metadata->>'status_code')::int AS status_code, (metadata->>'response_ms')::int AS response_ms,
                       ip_address, country_code
                FROM analytics_events
                WHERE event_type = 'api_request' AND (metadata->>'status_code')::int >= 400
                ORDER BY created_at DESC, id DESC LIMIT :limit""")
                .param("limit", limit)
                .query((row, number) -> new RequestFailure(instant(row, "created_at"), row.getString("path"),
                        row.getString("method"), row.getInt("status_code"),
                        longOrNull(row, "response_ms") == null ? null : row.getInt("response_ms"),
                        row.getString("ip_address"), row.getString("country_code"))).list();
    }

    @Override
    public Funnel funnel(Instant since) {
        return jdbc.sql("SELECT "
                        + "count(DISTINCT account_id) FILTER (WHERE event_type = 'signup') AS signups, "
                        + "count(DISTINCT account_id) FILTER (WHERE event_type = 'login') AS logins, "
                        + "count(DISTINCT account_id) FILTER (WHERE event_type = 'upload') AS uploaders, "
                        + "count(DISTINCT " + VISITOR + ") FILTER (WHERE event_type = 'download') AS downloaders "
                        + "FROM analytics_events WHERE created_at >= :since")
                .param("since", at(since))
                .query((row, number) -> new Funnel(row.getLong("signups"), row.getLong("logins"),
                        row.getLong("uploaders"), row.getLong("downloaders"))).single();
    }
}
