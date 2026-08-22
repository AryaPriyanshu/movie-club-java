package com.movieclub.api.club.discussion;

import java.time.Instant;

public record PostResponse(Long id, Long clubId, Long authorId, String authorUsername,
                           String title, String body, boolean spoiler, long commentCount,
                           Instant createdAt, Instant updatedAt) {}
