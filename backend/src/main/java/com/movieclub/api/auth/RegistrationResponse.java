package com.movieclub.api.auth;

public record RegistrationResponse(
        Long userId,
        String username,
        String email,
        boolean emailVerificationRequired,
        boolean verificationEmailSent,
        String devVerificationUrl,
        String message
) {}
