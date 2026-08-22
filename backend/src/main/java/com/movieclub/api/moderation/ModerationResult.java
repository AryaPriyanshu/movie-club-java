package com.movieclub.api.moderation;

public record ModerationResult(boolean allowed, boolean profanity, boolean nsfw, boolean harassment,
                               boolean spam, String reason, String source) {}
