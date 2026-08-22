package com.movieclub.api.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password", "password1", "12345678", "123456789", "qwerty123", "letmein123", "admin123"
    );

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AccountVerificationService verificationService;

    public AuthService(UserRepository userRepository, JwtService jwtService, PasswordEncoder passwordEncoder,
                       AccountVerificationService verificationService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.verificationService = verificationService;
    }

    @Transactional
    public RegistrationResponse register(RegisterRequest request) {
        String username = normalizeUsername(request.username());
        String email = normalizeEmail(request.email());
        String password = request.password();
        validateUsername(username);
        validateEmail(email);
        validatePassword(password, username, email);

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
        }

        User saved;
        try {
            saved = userRepository.saveAndFlush(new User(username, email, passwordEncoder.encode(password)));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email is already in use.");
        }

        VerificationResponse verification = verificationService.issue(saved, false);
        return new RegistrationResponse(
                saved.getId(), saved.getUsername(), saved.getEmail(), true,
                verification.emailSent(), verification.devVerificationUrl(), verification.message()
        );
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request == null ? "" : normalizeUsername(request.loginIdentifier());
        String password = request == null ? null : request.password();
        User user = (identifier.contains("@")
                ? userRepository.findByEmailIgnoreCase(normalizeEmail(identifier))
                : userRepository.findByUsernameIgnoreCase(identifier))
                .orElseThrow(this::invalidCredentials);

        if (password == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before logging in.");
        }
        return responseWithToken(user);
    }

    public AvailabilityResponse usernameAvailability(String rawUsername) {
        String username = normalizeUsername(rawUsername);
        if (username.length() < 3) return new AvailabilityResponse(false, username, "Use at least 3 characters.");
        if (username.length() > 50 || !username.matches("[A-Za-z0-9._-]+")) {
            return new AvailabilityResponse(false, username, "Use 3–50 letters, numbers, dots, underscores or hyphens.");
        }
        boolean available = !userRepository.existsByUsernameIgnoreCase(username);
        return new AvailabilityResponse(available, username, available ? "Username is available." : "Username is already taken.");
    }

    public AvailabilityResponse emailAvailability(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        if (!looksLikeEmail(email)) return new AvailabilityResponse(false, email, "Enter a valid email address.");
        boolean available = !userRepository.existsByEmailIgnoreCase(email);
        return new AvailabilityResponse(available, email, available ? "Email can be used." : "Email is already registered.");
    }

    public void validatePassword(String password, String username, String email) {
        if (!StringUtils.hasText(password) || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters.");
        }
        if (password.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be 128 characters or fewer.");
        }
        String lower = password.toLowerCase(Locale.ROOT);
        String emailLocal = email == null ? "" : email.split("@", 2)[0].toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(lower) || lower.equals(username.toLowerCase(Locale.ROOT)) || (!emailLocal.isBlank() && lower.equals(emailLocal))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a less predictable password.");
        }
    }

    public boolean passwordMatches(User user, String password) {
        return password != null && passwordEncoder.matches(password, user.getPasswordHash());
    }

    private AuthResponse responseWithToken(User user) {
        return new AuthResponse(user.getId(), user.getUsername(), user.getEmail(), user.getBio(), user.getAvatarUrl(),
                user.isEmailVerified(), jwtService.createToken(user), "Bearer");
    }

    private String normalizeUsername(String value) { return value == null ? "" : value.trim(); }
    private String normalizeEmail(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username/email or password.");
    }

    private void validateUsername(String username) {
        if (username.length() < 3 || username.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be between 3 and 50 characters.");
        }
        if (!username.matches("[A-Za-z0-9._-]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username can only contain letters, numbers, dots, underscores and hyphens.");
        }
    }

    private void validateEmail(String email) {
        if (!looksLikeEmail(email) || email.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }
    }

    private boolean looksLikeEmail(String email) {
        return email != null && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
}
