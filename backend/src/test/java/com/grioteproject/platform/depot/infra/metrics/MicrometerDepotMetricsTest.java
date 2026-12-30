package com.grioteproject.platform.depot.infra.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MicrometerDepotMetricsTest {

    @Test
    void recordsDepotAndDocumentEvents() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MicrometerDepotMetrics metrics = new MicrometerDepotMetrics(registry);

        metrics.submitted();
        metrics.submitted();
        metrics.approved();
        metrics.rejected();
        metrics.changesRequested();
        metrics.documentUploaded();
        metrics.documentDownloaded();

        assertThat(registry.get("griote.depots").tag("event", "submitted").counter().count()).isEqualTo(2.0);
        assertThat(registry.get("griote.depots").tag("event", "approved").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.depots").tag("event", "rejected").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.depots").tag("event", "changes_requested").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.documents").tag("event", "uploaded").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.documents").tag("event", "downloaded").counter().count()).isEqualTo(1.0);
    }

    @Test
    void preRegistersCountersAtZero() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        new MicrometerDepotMetrics(registry);

        assertThat(registry.get("griote.depots").tag("event", "submitted").counter().count()).isZero();
        assertThat(registry.get("griote.depots").tag("event", "approved").counter().count()).isZero();
        assertThat(registry.get("griote.depots").tag("event", "rejected").counter().count()).isZero();
        assertThat(registry.get("griote.depots").tag("event", "changes_requested").counter().count()).isZero();
        assertThat(registry.get("griote.documents").tag("event", "uploaded").counter().count()).isZero();
        assertThat(registry.get("griote.documents").tag("event", "downloaded").counter().count()).isZero();
    }
}
