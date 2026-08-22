package com.movieclub.api.club.watchnight;

import java.time.Instant;

public record WatchNightHistoryResponse(
        Long id, Long clubId, Long nominationId, Long tmdbId, String title, String posterUrl,
        String releaseDate, Double tmdbRating, Instant scheduledFor, Instant completedAt,
        double clubRating, long ratingCount, Integer currentUserRating, String currentUserReaction
) {}
