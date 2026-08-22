package com.movieclub.api.turn;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

@Service
public class TurnCredentialService {
    private final List<String> stunUrls;
    private final boolean enabled;
    private final List<String> turnUrls;
    private final String sharedSecret;
    private final Duration lifetime;

    public TurnCredentialService(
            @Value("${movieclub.stun.urls:stun:stun.l.google.com:19302}") String stunUrls,
            @Value("${movieclub.turn.enabled:false}") boolean enabled,
            @Value("${movieclub.turn.urls:}") String turnUrls,
            @Value("${movieclub.turn.shared-secret:}") String sharedSecret,
            @Value("${movieclub.turn.credential-minutes:60}") long credentialMinutes
    ) {
        this.stunUrls = splitUrls(stunUrls);
        this.enabled = enabled;
        this.turnUrls = splitUrls(turnUrls);
        this.sharedSecret = sharedSecret;
        this.lifetime = Duration.ofMinutes(Math.max(5, credentialMinutes));
    }

    public IceConfigResponse configuration(Long userId) {
        return configuration(userId, Instant.now());
    }

    IceConfigResponse configuration(Long userId, Instant now) {
        long expiresAt = now.plus(lifetime).getEpochSecond();
        List<IceServerResponse> servers = new ArrayList<>();
        if (!stunUrls.isEmpty()) servers.add(IceServerResponse.publicServer(stunUrls));

        if (enabled) {
            if (turnUrls.isEmpty() || sharedSecret.isBlank()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "TURN is enabled but not configured");
            }
            String username = expiresAt + ":" + userId;
            servers.add(new IceServerResponse(turnUrls, username, sign(username)));
        }
        return new IceConfigResponse(List.copyOf(servers), expiresAt);
    }

    private String sign(String username) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            return Base64.getEncoder().encodeToString(mac.doFinal(username.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create TURN credentials", exception);
        }
    }

    private static List<String> splitUrls(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(url -> !url.isBlank())
                .toList();
    }
}
