package com.grioteproject.platform.account.infra.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MicrometerAccountMetricsTest {

    @Test
    void recordsAccountAndLoginEvents() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MicrometerAccountMetrics metrics = new MicrometerAccountMetrics(registry);

        metrics.registered();
        metrics.verified();
        metrics.loginSucceeded();
        metrics.loginFailed();
        metrics.loginFailed();

        assertThat(registry.get("griote.accounts").tag("event", "registered").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.accounts").tag("event", "verified").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.logins").tag("outcome", "success").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("griote.logins").tag("outcome", "failure").counter().count()).isEqualTo(2.0);
    }

    @Test
    void preRegistersCountersAtZero() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        new MicrometerAccountMetrics(registry);

        assertThat(registry.get("griote.accounts").tag("event", "registered").counter().count()).isZero();
        assertThat(registry.get("griote.accounts").tag("event", "verified").counter().count()).isZero();
        assertThat(registry.get("griote.logins").tag("outcome", "success").counter().count()).isZero();
        assertThat(registry.get("griote.logins").tag("outcome", "failure").counter().count()).isZero();
    }
}
