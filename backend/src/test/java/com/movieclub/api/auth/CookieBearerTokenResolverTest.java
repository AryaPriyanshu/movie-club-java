package com.movieclub.api.auth;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CookieBearerTokenResolverTest {
    private final CookieBearerTokenResolver resolver = new CookieBearerTokenResolver("movieclub_session");

    @Test
    void readsTheSessionCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("unrelated", "ignore"), new Cookie("movieclub_session", "signed-token"));

        assertEquals("signed-token", resolver.resolve(request));
    }

    @Test
    void ignoresAuthorizationHeadersAndBlankCookies() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer exposed-token");
        request.setCookies(new Cookie("movieclub_session", ""));

        assertNull(resolver.resolve(request));
    }
}
