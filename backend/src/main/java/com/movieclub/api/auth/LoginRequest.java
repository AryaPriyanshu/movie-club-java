package com.movieclub.api.auth;

public record LoginRequest(
        String email,
        String identifier,
        String password
) {
    public String loginIdentifier() {
        return identifier != null && !identifier.isBlank() ? identifier : email;
    }
}
