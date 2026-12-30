package com.grioteproject.platform.shared.metrics;

import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JobMetricsTest {

    @Test
    void recordsLastSuccessTimestampAndDuration() {
        Instant now = Instant.parse("2026-06-01T12:00:00Z");
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JobMetrics metrics = new JobMetrics(registry, Clock.fixed(now, ZoneOffset.UTC), "scheduled_publication");

        assertThat(registry.get("griote.job.last.success.timestamp").tag("task", "scheduled_publication").gauge().value())
                .isZero();

        Timer.Sample sample = metrics.start();
        metrics.recordSuccess();
        metrics.stop(sample);

        assertThat(registry.get("griote.job.last.success.timestamp").tag("task", "scheduled_publication").gauge().value())
                .isEqualTo(now.toEpochMilli() / 1000.0);
        assertThat(registry.get("griote.job.duration").tag("task", "scheduled_publication").timer().count())
                .isEqualTo(1);
    }

    @Test
    void recordsDurationWithoutAdvancingTimestampOnFailure() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JobMetrics metrics = new JobMetrics(registry, Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC),
                "proof_retention");

        Timer.Sample sample = metrics.start();
        metrics.stop(sample);

        assertThat(registry.get("griote.job.last.success.timestamp").tag("task", "proof_retention").gauge().value())
                .isZero();
        assertThat(registry.get("griote.job.duration").tag("task", "proof_retention").timer().count())
                .isEqualTo(1);
    }
}
