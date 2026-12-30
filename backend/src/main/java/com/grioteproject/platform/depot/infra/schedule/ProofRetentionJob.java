package com.grioteproject.platform.depot.infra.schedule;

import com.grioteproject.platform.depot.application.ProofRetention;
import com.grioteproject.platform.shared.metrics.JobMetrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Once a night, erases the proofs whose review ended long enough ago. */
@Component
class ProofRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(ProofRetentionJob.class);

    private final ProofRetention retention;
    private final int days;
    private final JobMetrics metrics;

    ProofRetentionJob(ProofRetention retention, @Value("${app.proofs.retention-days}") int days,
                      MeterRegistry registry, Clock clock) {
        this.retention = retention;
        this.days = days;
        this.metrics = new JobMetrics(registry, clock, "proof_retention");
    }

    @Scheduled(cron = "0 30 3 * * *")
    void purge() {
        Timer.Sample sample = metrics.start();
        try {
            int depots = retention.purgeDecidedMoreThan(days);
            metrics.recordSuccess();
            if (depots > 0) log.info("Erased the proofs of {} depots reviewed more than {} days ago", depots, days);
        } catch (RuntimeException failed) {
            // The next night tries again; a failure here must never reach anyone else.
            log.error("Could not erase the old proofs: {}", failed.getMessage());
        } finally {
            metrics.stop(sample);
        }
    }
}
