package com.movieclub.api.turn;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TurnCredentialServiceTest {
    @Test
    void returnsStunAndShortLivedTurnCredentials() {
        TurnCredentialService service = new TurnCredentialService(
                "stun:stun.example.test:3478",
                true,
                "turn:turn.example.test:3478?transport=udp,turn:turn.example.test:3478?transport=tcp",
                "shared-secret",
                60
        );
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        IceConfigResponse response = service.configuration(42L, now);

        assertEquals(now.plusSeconds(3600).getEpochSecond(), response.expiresAt());
        assertEquals(2, response.iceServers().size());
        assertEquals("1767229200:42", response.iceServers().get(1).username());
        assertFalse(response.iceServers().get(1).credential().isBlank());
    }

    @Test
    void failsClosedWhenTurnIsEnabledWithoutASecret() {
        TurnCredentialService service = new TurnCredentialService("", true, "turn:localhost:3478", "", 60);

        assertThrows(ResponseStatusException.class, () -> service.configuration(1L));
    }
}
