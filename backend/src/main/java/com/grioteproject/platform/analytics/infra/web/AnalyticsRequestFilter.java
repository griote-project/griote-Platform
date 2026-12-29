package com.grioteproject.platform.analytics.infra.web;

import com.grioteproject.platform.analytics.application.AnalyticsRecorder;
import com.grioteproject.platform.analytics.domain.model.AnalyticsEvent;
import com.grioteproject.platform.analytics.domain.model.EventType;
import com.grioteproject.platform.analytics.domain.model.Origin;
import com.grioteproject.platform.shared.web.RequestAttributes;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Records every API request after it has been answered, and the sign-ups and sign-ins among them.
 * It sits in front of security so that refusals (401, 403) are counted too, which means the caller is
 * read from the bearer token here instead of from the security context. Writing happens on another
 * thread and is dropped when it cannot keep up: measuring must never slow or break a response.
 */
public class AnalyticsRequestFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsRequestFilter.class);
    private static final String BEARER = "Bearer ";
    private static final String UPTIME_PROBE = "Blackbox Exporter/";

    private final AnalyticsRecorder recorder;
    private final JwtDecoder tokens;
    private final Executor writer;

    public AnalyticsRequestFilter(AnalyticsRecorder recorder, JwtDecoder tokens, Executor writer) {
        this.recorder = recorder;
        this.tokens = tokens;
        this.writer = writer;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !tracked(request.getRequestURI(), request.getMethod());
    }

    /** Only the API, without its own dashboards (they would count themselves) and the files (every image is a request). */
    static boolean tracked(String path, String method) {
        return !"OPTIONS".equals(method) && path.startsWith("/api/") && !path.startsWith("/api/analytics")
                && !path.startsWith("/api/stats") && !path.startsWith("/api/files");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long started = System.nanoTime();
        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            long millis = (System.nanoTime() - started) / 1_000_000;
            if (!uptimeCheck(request, status)) record(request, status, millis);
        }
    }

    /** Our own monitoring asks every few seconds: counted, it would drown the visitors. Its failures stay visible. */
    private static boolean uptimeCheck(HttpServletRequest request, int status) {
        String agent = request.getHeader(HttpHeaders.USER_AGENT);
        return agent != null && agent.startsWith(UPTIME_PROBE) && status < HttpServletResponse.SC_BAD_REQUEST;
    }

    private void record(HttpServletRequest request, int status, long millis) {
        try {
            Origin origin = RequestOrigins.of(request);
            Long account = account(request);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("method", request.getMethod());
            details.put("path", request.getRequestURI());
            details.put("status_code", status);
            details.put("response_ms", millis);
            AnalyticsEvent apiRequest = AnalyticsEvent.of(EventType.API_REQUEST, account, origin).with(details);
            AnalyticsEvent milestone = milestone(request, status, origin);
            writer.execute(() -> {
                try {
                    recorder.record(apiRequest);
                    if (milestone != null) recorder.record(milestone);
                } catch (RuntimeException failed) {
                    log.warn("Analytics event not recorded: {}", failed.getMessage());
                }
            });
        } catch (RuntimeException failed) {
            log.warn("Analytics event not recorded: {}", failed.getMessage());
        }
    }

    /** A sign-up or a sign-in that succeeded: the controller left the account it resolved on the request. */
    private static AnalyticsEvent milestone(HttpServletRequest request, int status, Origin origin) {
        if (!"POST".equals(request.getMethod()) || request.getAttribute(RequestAttributes.ACCOUNT_ID) == null) return null;
        Long account = (Long) request.getAttribute(RequestAttributes.ACCOUNT_ID);
        String path = request.getRequestURI();
        if (path.equals("/api/auth/register") && status == HttpServletResponse.SC_CREATED) {
            return AnalyticsEvent.of(EventType.SIGNUP, account, origin);
        }
        if (path.equals("/api/auth/login") && status == HttpServletResponse.SC_OK) {
            return AnalyticsEvent.of(EventType.LOGIN, account, origin);
        }
        return null;
    }

    /** The account behind the request: the one a sign-in just resolved, else the one the bearer token names. */
    private Long account(HttpServletRequest request) {
        Object resolved = request.getAttribute(RequestAttributes.ACCOUNT_ID);
        if (resolved instanceof Long id) return id;
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) return null;
        try {
            return Long.valueOf(tokens.decode(header.substring(BEARER.length()).trim()).getSubject());
        } catch (RuntimeException invalidToken) {
            return null;
        }
    }
}
