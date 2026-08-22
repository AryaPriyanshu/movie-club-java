package com.movieclub.api.auth;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitServiceTest {
    @Test
    void blocksRequestsPastTheLimitAndResetsAfterTheWindow() {
        RateLimitService service = new RateLimitService();
        Instant start = Instant.parse("2026-01-01T00:00:00Z");

        assertTrue(service.acquire("login:client", 2, Duration.ofMinutes(1), start).allowed());
        assertTrue(service.acquire("login:client", 2, Duration.ofMinutes(1), start.plusSeconds(1)).allowed());
        RateLimitService.Decision blocked = service.acquire("login:client", 2, Duration.ofMinutes(1), start.plusSeconds(2));
        assertFalse(blocked.allowed());
        assertTrue(blocked.retryAfterSeconds() >= 58);
        assertTrue(service.acquire("login:client", 2, Duration.ofMinutes(1), start.plusSeconds(60)).allowed());
    }
}
