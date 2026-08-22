package com.movieclub.api.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    @Test
    void loginReturnsTheUserWithoutExposingTheToken() {
        AuthService auth = mock(AuthService.class);
        AccountVerificationService verification = mock(AccountVerificationService.class);
        SessionCookieService cookies = new SessionCookieService("movieclub_session", true, 24);
        AuthController controller = new AuthController(auth, verification, cookies);
        LoginRequest request = new LoginRequest(null, "movie-fan", "password");
        when(auth.login(request)).thenReturn(new AuthResponse(
                1L, "movie-fan", "fan@example.test", null, null, true, "signed-token", "Bearer"
        ));
        MockHttpServletResponse servletResponse = new MockHttpServletResponse();

        AuthResponse response = controller.login(request, servletResponse);

        assertNull(response.accessToken());
        String setCookie = servletResponse.getHeader(HttpHeaders.SET_COOKIE);
        assertTrue(setCookie.contains("movieclub_session=signed-token"));
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Strict"));
        assertFalse(response.username().isBlank());
    }
}
