package com.grioteproject.platform.analytics.infra.schedule;

import com.grioteproject.platform.analytics.application.AddressRetention;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Once a night, erases the network addresses the privacy page says are no longer kept. */
@Component
class AddressRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(AddressRetentionJob.class);

    private final AddressRetention retention;
    private final int days;

    AddressRetentionJob(AddressRetention retention, @Value("${app.analytics.address-retention-days}") int days) {
        this.retention = retention;
        this.days = days;
    }

    @Scheduled(cron = "0 45 3 * * *")
    void purge() {
        try {
            int events = retention.eraseOlderThan(days);
            if (events > 0) log.info("Erased the addresses of {} events older than {} days", events, days);
        } catch (RuntimeException failed) {
            // The next night tries again; a failure here must never reach anyone else.
            log.error("Could not erase the old addresses: {}", failed.getMessage());
        }
    }
}
