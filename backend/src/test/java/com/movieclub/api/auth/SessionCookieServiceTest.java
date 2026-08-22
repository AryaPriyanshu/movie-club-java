package com.movieclub.api.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionCookieServiceTest {
    private final SessionCookieService cookies = new SessionCookieService("movieclub_session", true, 12);

    @Test
    void issuesAnHttpOnlySecureStrictSessionCookie() {
        ResponseCookie cookie = cookies.issue("signed-token");

        assertEquals("movieclub_session", cookie.getName());
        assertEquals("signed-token", cookie.getValue());
        assertEquals("/", cookie.getPath());
        assertEquals(Duration.ofHours(12), cookie.getMaxAge());
        assertEquals("Strict", cookie.getSameSite());
        assertTrue(cookie.isHttpOnly());
        assertTrue(cookie.isSecure());
    }

    @Test
    void clearsTheSessionImmediately() {
        ResponseCookie cookie = cookies.clear();

        assertEquals("", cookie.getValue());
        assertEquals(Duration.ZERO, cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
    }
}
