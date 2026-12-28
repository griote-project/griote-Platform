package com.grioteproject.platform;

import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** The alerts and dashboards of monitoring/ read these names: a framework upgrade must not rename or drop them silently. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"management.prometheus.metrics.export.enabled=true"})
class MetricsEndpointIT extends PostgresIT {

    @Value("${local.server.port}")
    private int port;
    @Value("${local.management.port}")
    private int managementPort;

    private static HttpResponse<String> get(int port, String path) throws Exception {
        return HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("Prometheus finds the request, database pool and memory metrics the monitoring relies on")
    void exposesTheMetricsTheMonitoringReads() throws Exception {
        assertThat(get(port, "/api/categories").statusCode()).isEqualTo(200);

        HttpResponse<String> metrics = get(managementPort, "/actuator/prometheus");

        assertThat(metrics.statusCode()).isEqualTo(200);
        assertThat(metrics.body()).contains("http_server_requests_seconds_count", "hikaricp_connections_pending",
                "hikaricp_connections_active", "jvm_memory_used_bytes", "jvm_memory_max_bytes");
    }
}
