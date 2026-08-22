package com.movieclub.api.club.watchnight;

import java.time.Instant;

public record NominationResponse(
        Long id,
        Long clubId,
        Long tmdbId,
        String title,
        String posterUrl,
        String releaseDate,
        Double tmdbRating,
        Long nominatedBy,
        String nominatedByUsername,
        long voteCount,
        boolean votedByCurrentUser,
        Instant createdAt
) {}
