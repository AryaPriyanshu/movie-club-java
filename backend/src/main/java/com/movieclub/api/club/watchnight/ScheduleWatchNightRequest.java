package com.movieclub.api.club.watchnight;

import java.time.Instant;

public record ScheduleWatchNightRequest(
        Long nominationId,
        Instant scheduledFor
) {}
