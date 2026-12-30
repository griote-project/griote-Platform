package com.grioteproject.platform.depot.infra.metrics;

import com.grioteproject.platform.depot.domain.port.DepotMetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class MicrometerDepotMetrics implements DepotMetrics {

    private final Counter submitted;
    private final Counter approved;
    private final Counter rejected;
    private final Counter changesRequested;
    private final Counter documentUploaded;
    private final Counter documentDownloaded;

    public MicrometerDepotMetrics(MeterRegistry registry) {
        this.submitted = counter(registry, "griote.depots", "submitted");
        this.approved = counter(registry, "griote.depots", "approved");
        this.rejected = counter(registry, "griote.depots", "rejected");
        this.changesRequested = counter(registry, "griote.depots", "changes_requested");
        this.documentUploaded = counter(registry, "griote.documents", "uploaded");
        this.documentDownloaded = counter(registry, "griote.documents", "downloaded");
    }

    private static Counter counter(MeterRegistry registry, String name, String event) {
        return Counter.builder(name).tag("event", event).register(registry);
    }

    @Override
    public void submitted() {
        submitted.increment();
    }

    @Override
    public void approved() {
        approved.increment();
    }

    @Override
    public void rejected() {
        rejected.increment();
    }

    @Override
    public void changesRequested() {
        changesRequested.increment();
    }

    @Override
    public void documentUploaded() {
        documentUploaded.increment();
    }

    @Override
    public void documentDownloaded() {
        documentDownloaded.increment();
    }
}
