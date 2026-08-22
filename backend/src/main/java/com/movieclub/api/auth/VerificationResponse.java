package com.movieclub.api.auth;

public record VerificationResponse(boolean verified, boolean emailSent, String devVerificationUrl, String message) {}
