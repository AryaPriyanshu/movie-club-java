package com.movieclub.api.club.discussion;

public record CreatePostRequest(
        String title,
        String body,
        boolean spoiler
) {}
