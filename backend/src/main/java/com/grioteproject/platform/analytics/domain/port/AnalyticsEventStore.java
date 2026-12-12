package com.grioteproject.platform.analytics.domain.port;

import com.grioteproject.platform.analytics.domain.model.AnalyticsEvent;

import java.time.Instant;

/** Where events are kept. They are only ever added; what identifies a visitor is erased with age. */
public interface AnalyticsEventStore {

    void append(AnalyticsEvent event);

    /** Erases the network address and browser of every event older than this; returns how many had one. */
    int eraseAddressesBefore(Instant cutoff);
}
