package com.example.tts_in_spring.security;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Allows a set number of attempts per key within a time window.
 * Counts are held in memory, so they reset on restart and aren't shared between instances.
 */
public class AttemptLimiter {
    // Stops someone filling the memory by trying endless different emails
    private static final int MAX_KEYS = 10_000;

    private record Attempts(int count, Instant expiresAt) {}

    private final int maxAttempts;
    private final Duration window;
    private final Map<String, Attempts> attemptsByKey = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Attempts> eldest) {
            return size() > MAX_KEYS;
        }
    };

    public AttemptLimiter(int maxAttempts, Duration window) {
        this.maxAttempts = maxAttempts;
        this.window = window;
    }

    /** Counts an attempt. Returns false if the key has none left. */
    public synchronized boolean tryAttempt(String key) {
        Instant now = Instant.now();
        Attempts current = attemptsByKey.get(key);

        if (current == null || !now.isBefore(current.expiresAt())) {
            attemptsByKey.remove(key);
            attemptsByKey.put(key, new Attempts(1, now.plus(window)));
            return true;
        }

        if (current.count() >= maxAttempts) {
            return false;
        }

        attemptsByKey.put(key, new Attempts(current.count() + 1, current.expiresAt()));
        return true;
    }

    public synchronized void reset(String key) {
        attemptsByKey.remove(key);
    }
}
