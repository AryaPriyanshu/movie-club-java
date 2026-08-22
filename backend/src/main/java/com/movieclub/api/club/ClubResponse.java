package com.movieclub.api.club;

import java.time.Instant;

public record ClubResponse(
        Long id,
        String name,
        String slug,
        String description,
        long memberCount,
        Long createdBy,
        String visibility,
        String watchRoomAccess,
        Instant createdAt
) {}
