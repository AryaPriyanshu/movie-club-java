package com.movieclub.api.club.invite;

import java.time.Instant;

public record InvitePreviewResponse(Long clubId, String clubName, String clubSlug, String description, long memberCount, Instant expiresAt, boolean active) {}
