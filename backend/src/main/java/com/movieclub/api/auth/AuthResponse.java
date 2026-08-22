package com.movieclub.api.auth;

public record AuthResponse(
        Long id,
        String username,
        String email,
        String bio,
        String avatarUrl,
        boolean emailVerified,
        String accessToken,
        String tokenType
) {
    public AuthResponse withoutAccessToken() {
        return new AuthResponse(id, username, email, bio, avatarUrl, emailVerified, null, tokenType);
    }
}
