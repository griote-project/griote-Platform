package com.grioteproject.platform.analytics.infra.web;

import com.grioteproject.platform.analytics.application.AnalyticsRecorder;
import com.grioteproject.platform.analytics.domain.model.AnalyticsEvent;
import com.grioteproject.platform.analytics.domain.model.EventType;
import com.grioteproject.platform.shared.web.RequestAttributes;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnalyticsRequestFilterTest {

    private final AnalyticsRecorder recorder = mock(AnalyticsRecorder.class);
    private final JwtDecoder tokens = mock(JwtDecoder.class);
    private final AnalyticsRequestFilter filter = new AnalyticsRequestFilter(recorder, tokens, Runnable::run);

    private List<AnalyticsEvent> run(MockHttpServletRequest request, int status) throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> ((MockHttpServletResponse) res).setStatus(status);
        filter.doFilter(request, response, chain);
        ArgumentCaptor<AnalyticsEvent> captured = ArgumentCaptor.forClass(AnalyticsEvent.class);
        org.mockito.Mockito.verify(recorder, org.mockito.Mockito.atLeast(0)).record(captured.capture());
        return new ArrayList<>(captured.getAllValues());
    }

    private static MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("203.0.113.9");
        return request;
    }

    private static Jwt token(String subject) {
        return new Jwt("t", Instant.now(), Instant.now().plusSeconds(60), java.util.Map.of("alg", "HS256"), java.util.Map.of("sub", subject));
    }

    @Test
    @DisplayName("an API request is recorded with its method, path, status and duration")
    void recordsRequest() throws Exception {
        List<AnalyticsEvent> events = run(request("GET", "/api/depots"), 200);

        assertThat(events).hasSize(1);
        AnalyticsEvent event = events.get(0);
        assertThat(event.type()).isEqualTo(EventType.API_REQUEST);
        assertThat(event.accountId()).isNull();
        assertThat(event.origin().ip()).isEqualTo("203.0.113.9");
        assertThat(event.metadata()).containsEntry("method", "GET").containsEntry("path", "/api/depots")
                .containsEntry("status_code", 200).containsKey("response_ms");
    }

    @Test
    @DisplayName("the caller is the account named by a valid bearer token, and nobody for an invalid one")
    void callerFromToken() throws Exception {
        when(tokens.decode("good")).thenReturn(token("42"));
        when(tokens.decode("bad")).thenThrow(new JwtException("expired"));
        MockHttpServletRequest signedIn = request("GET", "/api/depots");
        signedIn.addHeader("Authorization", "Bearer good");
        MockHttpServletRequest expired = request("GET", "/api/depots");
        expired.addHeader("Authorization", "Bearer bad");

        assertThat(run(signedIn, 200).get(0).accountId()).isEqualTo(42L);
        org.mockito.Mockito.clearInvocations(recorder);
        assertThat(run(expired, 401).get(0).accountId()).isNull();
    }

    @Test
    @DisplayName("a successful sign-up and a successful sign-in also record their own event, for the account the controller resolved")
    void milestones() throws Exception {
        MockHttpServletRequest register = request("POST", "/api/auth/register");
        register.setAttribute(RequestAttributes.ACCOUNT_ID, 7L);

        List<AnalyticsEvent> signup = run(register, 201);

        assertThat(signup).extracting(AnalyticsEvent::type).containsExactly(EventType.API_REQUEST, EventType.SIGNUP);
        assertThat(signup).extracting(AnalyticsEvent::accountId).containsOnly(7L);

        org.mockito.Mockito.clearInvocations(recorder);
        MockHttpServletRequest login = request("POST", "/api/auth/login");
        login.setAttribute(RequestAttributes.ACCOUNT_ID, 7L);

        assertThat(run(login, 200)).extracting(AnalyticsEvent::type).containsExactly(EventType.API_REQUEST, EventType.LOGIN);
    }

    @Test
    @DisplayName("our own uptime checks are left out, unless they fail")
    void uptimeChecks() throws Exception {
        MockHttpServletRequest check = request("GET", "/api/categories");
        check.addHeader("User-Agent", "Blackbox Exporter/0.25.0");

        assertThat(run(check, 200)).isEmpty();
        assertThat(run(check, 503)).hasSize(1);
    }

    @Test
    @DisplayName("a refused sign-in records no sign-in event")
    void refusedLogin() throws Exception {
        assertThat(run(request("POST", "/api/auth/login"), 401)).extracting(AnalyticsEvent::type)
                .containsExactly(EventType.API_REQUEST);
    }

    @Test
    @DisplayName("a request that ends in an exception is recorded as a server error, and the exception still reaches the caller")
    void exceptions() {
        FilterChain failing = (req, res) -> {
            throw new ServletException("boom");
        };

        assertThatThrownBy(() -> filter.doFilter(request("GET", "/api/depots"), new MockHttpServletResponse(), failing))
                .isInstanceOf(ServletException.class);

        ArgumentCaptor<AnalyticsEvent> captured = ArgumentCaptor.forClass(AnalyticsEvent.class);
        verify(recorder).record(captured.capture());
        assertThat(captured.getValue().metadata()).containsEntry("status_code", 500);
    }

    @Test
    @DisplayName("preflights, other routes, the dashboards and the files are not recorded")
    void untracked() throws Exception {
        assertThat(AnalyticsRequestFilter.tracked("/api/depots", "GET")).isTrue();
        assertThat(AnalyticsRequestFilter.tracked("/api/depots", "OPTIONS")).isFalse();
        assertThat(AnalyticsRequestFilter.tracked("/actuator/health", "GET")).isFalse();
        assertThat(AnalyticsRequestFilter.tracked("/swagger-ui/index.html", "GET")).isFalse();
        assertThat(AnalyticsRequestFilter.tracked("/api/analytics/overview", "GET")).isFalse();
        assertThat(AnalyticsRequestFilter.tracked("/api/stats/dashboard", "GET")).isFalse();
        assertThat(AnalyticsRequestFilter.tracked("/api/files/a.png", "GET")).isFalse();

        run(request("GET", "/api/files/a.png"), 200);
        verify(recorder, never()).record(any());
    }

    @Test
    @DisplayName("a recorder that fails never breaks the response")
    void recorderFailure() throws Exception {
        doThrow(new IllegalStateException("database down")).when(recorder).record(any());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("GET", "/api/depots"), response, (req, res) -> ((MockHttpServletResponse) res).setStatus(200));

        assertThat(response.getStatus()).isEqualTo(200);
    }
}
