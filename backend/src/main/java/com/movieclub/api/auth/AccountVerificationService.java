package com.movieclub.api.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AccountVerificationService {
    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final AccountEmailService emailService;
    private final Duration expiry;
    private final SecureRandom random = new SecureRandom();

    public AccountVerificationService(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            AccountEmailService emailService,
            @Value("${movieclub.mail.verification-hours:24}") long verificationHours
    ) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.expiry = Duration.ofHours(Math.max(1, verificationHours));
    }

    @Transactional
    public VerificationResponse issue(User user, boolean enforceCooldown) {
        if (user.isEmailVerified()) {
            return new VerificationResponse(true, false, null, "Email is already verified.");
        }

        if (enforceCooldown) {
            tokenRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId()).ifPresent(latest -> {
                if (latest.getCreatedAt().isAfter(Instant.now().minusSeconds(60))) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait a minute before requesting another verification email.");
                }
            });
        }

        tokenRepository.deleteByUserIdAndUsedAtIsNull(user.getId());
        String rawToken = generateToken();
        tokenRepository.save(new EmailVerificationToken(user.getId(), hash(rawToken), Instant.now().plus(expiry)));
        AccountEmailService.Delivery delivery = emailService.sendVerification(user, rawToken);
        String message = delivery.sent()
                ? "Verification email sent. Check your inbox and spam folder."
                : delivery.devUrl() != null
                    ? "Account created. Email delivery is not configured locally, so use the development verification link below."
                    : "Account created, but the verification email could not be delivered. Check the mail configuration and use Resend verification.";
        return new VerificationResponse(false, delivery.sent(), delivery.devUrl(), message);
    }

    @Transactional
    public VerificationResponse verify(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification token is required.");
        }
        EmailVerificationToken token = tokenRepository.findByTokenHash(hash(rawToken.trim()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification link is invalid or has already been replaced."));
        if (token.isUsed()) {
            User user = userRepository.findById(token.getUserId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
            return new VerificationResponse(user.isEmailVerified(), false, null, "Email is already verified.");
        }
        if (token.isExpired()) {
            throw new ResponseStatusException(HttpStatus.GONE, "Verification link has expired. Request a new one.");
        }
        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        user.markEmailVerified();
        token.markUsed();
        userRepository.save(user);
        tokenRepository.save(token);
        return new VerificationResponse(true, false, null, "Email verified. You can now log in.");
    }

    @Transactional
    public VerificationResponse resend(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalized).orElse(null);
        if (user == null) {
            return new VerificationResponse(false, false, null, "If an unverified account exists for that email, a verification message will be sent.");
        }
        return issue(user, true);
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Could not create verification token", ex);
        }
    }
}
