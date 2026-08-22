package com.movieclub.api.auth;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final AccountVerificationService verificationService;
    private final SessionCookieService sessionCookies;

    public AuthController(AuthService authService, AccountVerificationService verificationService,
                          SessionCookieService sessionCookies) {
        this.authService = authService;
        this.verificationService = verificationService;
        this.sessionCookies = sessionCookies;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@RequestBody RegisterRequest request) { return authService.register(request); }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request, HttpServletResponse response) {
        AuthResponse authenticated = authService.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookies.issue(authenticated.accessToken()).toString());
        return authenticated.withoutAccessToken();
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookies.clear().toString());
    }

    @GetMapping("/availability/username")
    public AvailabilityResponse usernameAvailability(@RequestParam String username) {
        return authService.usernameAvailability(username);
    }

    @GetMapping("/availability/email")
    public AvailabilityResponse emailAvailability(@RequestParam String email) {
        return authService.emailAvailability(email);
    }

    @PostMapping("/verify-email")
    public VerificationResponse verifyEmail(@RequestParam String token) { return verificationService.verify(token); }

    @PostMapping("/resend-verification")
    public VerificationResponse resendVerification(@RequestBody ResendVerificationRequest request) {
        return verificationService.resend(request.email());
    }
}
