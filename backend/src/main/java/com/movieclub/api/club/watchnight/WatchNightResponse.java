package com.movieclub.api.club.watchnight;

import java.time.Instant;

public record WatchNightResponse(
        Long id,
        Long clubId,
        Long nominationId,
        Long tmdbId,
        String title,
        String posterUrl,
        String releaseDate,
        Double tmdbRating,
        Instant scheduledFor,
        Long createdBy,
        String createdByUsername,
        String status,
        Instant createdAt
) {}
