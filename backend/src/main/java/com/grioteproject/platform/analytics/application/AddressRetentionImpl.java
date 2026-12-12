package com.grioteproject.platform.analytics.application;

import com.grioteproject.platform.analytics.domain.port.AnalyticsEventStore;

import java.time.Clock;
import java.time.Duration;

public class AddressRetentionImpl implements AddressRetention {

    private final AnalyticsEventStore events;
    private final Clock clock;

    public AddressRetentionImpl(AnalyticsEventStore events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    @Override
    public int eraseOlderThan(int days) {
        return events.eraseAddressesBefore(clock.instant().minus(Duration.ofDays(days)));
    }
}
