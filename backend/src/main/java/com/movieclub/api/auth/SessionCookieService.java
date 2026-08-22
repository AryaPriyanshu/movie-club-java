package com.movieclub.api.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class SessionCookieService {
    private final String cookieName;
    private final boolean secure;
    private final Duration lifetime;

    public SessionCookieService(
            @Value("${movieclub.auth.cookie-name:movieclub_session}") String cookieName,
            @Value("${movieclub.auth.cookie-secure:false}") boolean secure,
            @Value("${movieclub.auth.session-hours:24}") long sessionHours
    ) {
        this.cookieName = cookieName;
        this.secure = secure;
        this.lifetime = Duration.ofHours(Math.max(1, sessionHours));
    }

    public String cookieName() {
        return cookieName;
    }

    public ResponseCookie issue(String token) {
        return base(token).maxAge(lifetime).build();
    }

    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(cookieName, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/");
    }
}
