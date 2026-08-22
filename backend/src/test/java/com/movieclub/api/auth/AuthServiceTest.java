package com.movieclub.api.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private UserRepository userRepository;
    private JwtService jwtService;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private User verifiedUser;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        jwtService = mock(JwtService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        AccountVerificationService verificationService = mock(AccountVerificationService.class);
        authService = new AuthService(userRepository, jwtService, passwordEncoder, verificationService);

        verifiedUser = new User("MovieFan", "fan@example.test", "encoded-password");
        verifiedUser.markEmailVerified();
        when(passwordEncoder.matches("correct-password", "encoded-password")).thenReturn(true);
        when(jwtService.createToken(verifiedUser)).thenReturn("signed-token");
    }

    @Test
    void logsInWithUsernameIgnoringCase() {
        when(userRepository.findByUsernameIgnoreCase("moviefan")).thenReturn(Optional.of(verifiedUser));

        AuthResponse response = authService.login(new LoginRequest(null, "  moviefan  ", "correct-password"));

        assertEquals("MovieFan", response.username());
        assertEquals("signed-token", response.accessToken());
        verify(userRepository).findByUsernameIgnoreCase("moviefan");
    }

    @Test
    void keepsEmailLoginCompatibleWithExistingClients() {
        when(userRepository.findByEmailIgnoreCase("fan@example.test")).thenReturn(Optional.of(verifiedUser));

        AuthResponse response = authService.login(new LoginRequest(" FAN@EXAMPLE.TEST ", null, "correct-password"));

        assertEquals("fan@example.test", response.email());
        verify(userRepository).findByEmailIgnoreCase("fan@example.test");
    }

    @Test
    void returnsNeutralErrorForUnknownIdentifier() {
        when(userRepository.findByUsernameIgnoreCase("nobody")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest(null, "nobody", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        assertEquals("Invalid username/email or password.", error.getReason());
    }
}
