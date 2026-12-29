package com.grioteproject.platform.account.infra.web;

import com.grioteproject.platform.account.infra.security.InMemoryAttemptThrottle;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ScannerFilterTest {

    private final ScannerFilter filter = new ScannerFilter(new InMemoryAttemptThrottle(3, Duration.ofMinutes(15)),
            new ObjectMapper(), Clock.fixed(Instant.parse("2026-06-01T10:00:00Z"), ZoneOffset.UTC));

    private int get(String path, String client) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRemoteAddr(client);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(401));
        return response.getStatus();
    }

    @Test
    @DisplayName("an address that keeps looking for secrets is shut out of every route, the others are not")
    void blocksScanner() throws Exception {
        for (int i = 0; i < 3; i++) assertThat(get("/api/.env", "203.0.113.5")).isEqualTo(401);

        assertThat(get("/api/depots", "203.0.113.5")).isEqualTo(429);
        assertThat(get("/api/depots", "203.0.113.6")).isEqualTo(401);
    }

    @Test
    @DisplayName("refused calls to our own routes never shut a shared address out")
    void ordinaryRefusalsDoNotCount() throws Exception {
        for (int i = 0; i < 20; i++) assertThat(get("/api/auth/refresh", "203.0.113.5")).isEqualTo(401);
    }

    @Test
    @DisplayName("the proxy's own address is never blocked")
    void neverBlocksTheProxy() throws Exception {
        for (int i = 0; i < 5; i++) assertThat(get("/api/.env", "172.18.0.1")).isEqualTo(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/graphql/.env", "/api/.git/config", "/api/v1/env", "/api/config/env.js", "/api/graphql",
            "/api/appsettings.json", "/api/graphql/runtime-config.json", "/api/config.php", "/wp-login.php", "/.aws/credentials"})
    void recognisesProbes(String path) {
        assertThat(ScannerFilter.isProbe(path)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/depots/6/documents/3/content", "/api/users/me", "/api/files/a.env", "/api/site",
            "/api/seo/robots", "/api/authors/1", "/v3/api-docs/swagger-config", "/.well-known/security.txt"})
    void leavesRealRoutesAlone(String path) {
        assertThat(ScannerFilter.isProbe(path)).isFalse();
    }
}
