package com.movieclub.api.club.discussion;

import java.time.Instant;

public record CommentResponse(Long id, Long postId, Long authorId, String authorUsername,
                              String body, Instant createdAt, Instant updatedAt) {}
