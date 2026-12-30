package com.grioteproject.platform.analytics.infra.schedule;

import com.grioteproject.platform.analytics.application.AddressRetention;
import com.grioteproject.platform.shared.metrics.JobMetrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Once a night, erases the network addresses the privacy page says are no longer kept. */
@Component
class AddressRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(AddressRetentionJob.class);

    private final AddressRetention retention;
    private final int days;
    private final JobMetrics metrics;

    AddressRetentionJob(AddressRetention retention, @Value("${app.analytics.address-retention-days}") int days,
                        MeterRegistry registry, Clock clock) {
        this.retention = retention;
        this.days = days;
        this.metrics = new JobMetrics(registry, clock, "address_retention");
    }

    @Scheduled(cron = "0 45 3 * * *")
    void purge() {
        Timer.Sample sample = metrics.start();
        try {
            int events = retention.eraseOlderThan(days);
            metrics.recordSuccess();
            if (events > 0) log.info("Erased the addresses of {} events older than {} days", events, days);
        } catch (RuntimeException failed) {
            // The next night tries again; a failure here must never reach anyone else.
            log.error("Could not erase the old addresses: {}", failed.getMessage());
        } finally {
            metrics.stop(sample);
        }
    }
}
