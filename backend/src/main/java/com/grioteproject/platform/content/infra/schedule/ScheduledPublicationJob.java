package com.grioteproject.platform.content.infra.schedule;

import com.grioteproject.platform.content.application.ScheduledPublication;
import com.grioteproject.platform.shared.metrics.JobMetrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Every minute, puts online what the team scheduled. */
@Component
class ScheduledPublicationJob {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPublicationJob.class);

    private final ScheduledPublication publication;
    private final JobMetrics metrics;

    ScheduledPublicationJob(ScheduledPublication publication, MeterRegistry registry, Clock clock) {
        this.publication = publication;
        this.metrics = new JobMetrics(registry, clock, "scheduled_publication");
    }

    @Scheduled(cron = "0 * * * * *")
    void publish() {
        Timer.Sample sample = metrics.start();
        try {
            int published = publication.publishDue();
            metrics.recordSuccess();
            if (published > 0) log.info("Published {} scheduled pieces of content", published);
        } catch (RuntimeException failed) {
            // The next minute tries again; a failure here must never reach anyone else.
            log.error("Could not publish the scheduled content: {}", failed.getMessage());
        } finally {
            metrics.stop(sample);
        }
    }
}
