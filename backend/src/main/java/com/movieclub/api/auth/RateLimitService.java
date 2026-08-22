package com.movieclub.api.auth;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public Decision acquire(String key, int limit, Duration duration, Instant now) {
        Window window = windows.compute(key, (ignored, current) -> {
            if (current == null || !now.isBefore(current.resetAt)) {
                return new Window(now.plus(duration), 1);
            }
            current.count++;
            return current;
        });
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().resetAt));
        }
        long retryAfter = Math.max(1, Duration.between(now, window.resetAt).toSeconds());
        return new Decision(window.count <= limit, retryAfter);
    }

    public record Decision(boolean allowed, long retryAfterSeconds) {}

    private static final class Window {
        private final Instant resetAt;
        private int count;

        private Window(Instant resetAt, int count) {
            this.resetAt = resetAt;
            this.count = count;
        }
    }
}
