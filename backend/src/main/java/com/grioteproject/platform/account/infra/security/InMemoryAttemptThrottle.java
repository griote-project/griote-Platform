package com.grioteproject.platform.account.infra.security;

import com.grioteproject.platform.account.domain.port.AttemptThrottle;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Attempts kept in memory: one API instance serves the platform, and a restart forgiving everyone
 * is a fair price for not writing every wrong password to the database.
 */
public class InMemoryAttemptThrottle implements AttemptThrottle {

    /** Guesses at random addresses must not grow the map without end. */
    private static final int PURGE_ABOVE = 10_000;

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final int limit;
    private final Duration window;

    public InMemoryAttemptThrottle(int limit, Duration window) {
        this.limit = limit;
        this.window = window;
    }

    @Override
    public boolean blocked(String key, Instant now) {
        Deque<Instant> recent = attempts.get(key);
        if (recent == null) return false;
        synchronized (recent) {
            forget(recent, now);
            return recent.size() >= limit;
        }
    }

    @Override
    public void record(String key, Instant now) {
        if (attempts.size() > PURGE_ABOVE) purge(now);
        Deque<Instant> recent = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (recent) {
            forget(recent, now);
            recent.addLast(now);
        }
    }

    @Override
    public void forgive(String key) {
        attempts.remove(key);
    }

    private void forget(Deque<Instant> recent, Instant now) {
        Instant oldest = now.minus(window);
        while (!recent.isEmpty() && recent.peekFirst().isBefore(oldest)) recent.pollFirst();
    }

    private void purge(Instant now) {
        attempts.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                forget(entry.getValue(), now);
                return entry.getValue().isEmpty();
            }
        });
    }
}
