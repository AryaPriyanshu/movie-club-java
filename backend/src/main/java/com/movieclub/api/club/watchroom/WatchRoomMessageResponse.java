package com.movieclub.api.club.watchroom;

import java.time.Instant;
public record WatchRoomMessageResponse(Long id, Long clubId, Long userId, String username, String body, Instant createdAt) {}
