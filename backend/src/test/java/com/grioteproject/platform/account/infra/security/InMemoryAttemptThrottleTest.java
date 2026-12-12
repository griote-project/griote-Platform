package com.grioteproject.platform.account.infra.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryAttemptThrottleTest {

    private static final int LIMIT = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final InMemoryAttemptThrottle throttle = new InMemoryAttemptThrottle(LIMIT, WINDOW);
    private final Instant start = Instant.parse("2026-06-01T10:00:00Z");

    private void fail(String key, int times, Instant at) {
        for (int i = 0; i < times; i++) throttle.record(key, at);
    }

    @Test
    @DisplayName("five failures in the window block the key, four do not, and other keys are untouched")
    void blocksAtTheLimit() {
        fail("awa@example.com", LIMIT - 1, start);
        assertThat(throttle.blocked("awa@example.com", start)).isFalse();

        throttle.record("awa@example.com", start);

        assertThat(throttle.blocked("awa@example.com", start)).isTrue();
        assertThat(throttle.blocked("paul@example.com", start)).isFalse();
    }

    @Test
    @DisplayName("failures older than the window are forgotten, so the block lifts by itself")
    void liftsAfterTheWindow() {
        fail("awa@example.com", LIMIT, start);

        assertThat(throttle.blocked("awa@example.com", start.plus(WINDOW).minusSeconds(1))).isTrue();
        assertThat(throttle.blocked("awa@example.com", start.plus(WINDOW).plusSeconds(1))).isFalse();
    }

    @Test
    @DisplayName("a success wipes the failures of that key")
    void successResets() {
        fail("awa@example.com", LIMIT - 1, start);

        throttle.forgive("awa@example.com");
        fail("awa@example.com", 2, start.plus(Duration.ofMinutes(1)));

        assertThat(throttle.blocked("awa@example.com", start.plus(Duration.ofMinutes(1)))).isFalse();
    }
}
