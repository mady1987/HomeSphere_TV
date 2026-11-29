package com.homesphere.backend;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LocalRateLimiter {
    private final ConcurrentHashMap<String, ArrayDeque<Instant>> attempts = new ConcurrentHashMap<>();

    public boolean allow(String key, int limit, Duration window) {
        Instant now = Instant.now();
        if (attempts.size() > 2048) {
            attempts.entrySet().removeIf(entry -> {
                ArrayDeque<Instant> queue = entry.getValue();
                synchronized (queue) { return queue.isEmpty() || queue.peekLast().isBefore(now.minus(window.multipliedBy(2))); }
            });
            if (attempts.size() > 4096 && !attempts.containsKey(key)) return false;
        }
        ArrayDeque<Instant> bucket = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (bucket) {
            Instant cutoff = now.minus(window);
            while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) bucket.removeFirst();
            if (bucket.size() >= limit) return false;
            bucket.addLast(now);
            return true;
        }
    }
}
