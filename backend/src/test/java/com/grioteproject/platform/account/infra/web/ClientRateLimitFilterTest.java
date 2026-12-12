package com.grioteproject.platform.account.infra.web;

import com.grioteproject.platform.account.infra.security.InMemoryAttemptThrottle;
import com.grioteproject.platform.account.infra.web.ClientRateLimitFilter.Limit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ClientRateLimitFilterTest {

    private final ClientRateLimitFilter filter = new ClientRateLimitFilter(Map.of(
            "/api/auth/login", new Limit(new InMemoryAttemptThrottle(2, Duration.ofMinutes(15)), true),
            "/api/auth/register", new Limit(new InMemoryAttemptThrottle(2, Duration.ofHours(1)), false)),
            new ObjectMapper().registerModule(new JavaTimeModule()),
            Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

    private int post(String path, String client, int answer) throws Exception {
        return call("POST", path, client, answer).getStatus();
    }

    private MockHttpServletResponse call(String method, String path, String client, int answer) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        request.setRemoteAddr(client);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(answer));
        return response;
    }

    @Test
    @DisplayName("every call counts on a limited route, and the next one is refused without reaching it")
    void refusesOverTheLimit() throws Exception {
        assertThat(post("/api/auth/register", "10.0.0.1", 201)).isEqualTo(201);
        assertThat(post("/api/auth/register", "10.0.0.1", 201)).isEqualTo(201);

        MockHttpServletResponse refused = call("POST", "/api/auth/register", "10.0.0.1", 201);

        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isNotBlank();
        assertThat(refused.getContentAsString()).contains("TOO_MANY_REQUESTS");
        assertThat(post("/api/auth/register", "10.0.0.2", 201)).isEqualTo(201);
    }

    @Test
    @DisplayName("on the login route only wrong passwords count")
    void rightPasswordsDoNotCount() throws Exception {
        for (int i = 0; i < 5; i++) assertThat(post("/api/auth/login", "10.0.0.1", 200)).isEqualTo(200);

        post("/api/auth/login", "10.0.0.1", 400);
        post("/api/auth/login", "10.0.0.1", 400);

        assertThat(post("/api/auth/login", "10.0.0.1", 200)).isEqualTo(429);
    }

    @Test
    @DisplayName("other routes and preflight requests are left alone")
    void leavesTheRestAlone() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(call("OPTIONS", "/api/auth/register", "10.0.0.1", 200).getStatus()).isEqualTo(200);
            assertThat(post("/api/auth/refresh", "10.0.0.1", 200)).isEqualTo(200);
        }
        assertThat(post("/api/auth/register", "10.0.0.1", 201)).isEqualTo(201);
    }
}
