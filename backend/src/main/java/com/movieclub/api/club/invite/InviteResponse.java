package com.movieclub.api.club.invite;

import java.time.Instant;

public record InviteResponse(Long id, Long clubId, String clubName, String clubSlug, String token, Instant expiresAt, Instant createdAt) {}
