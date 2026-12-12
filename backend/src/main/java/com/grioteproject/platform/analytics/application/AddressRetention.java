package com.grioteproject.platform.analytics.application;

public interface AddressRetention {

    /** Erases who-by-network from events older than this many days; the events stay in the counts. */
    int eraseOlderThan(int days);
}
