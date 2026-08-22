package com.movieclub.api.auth;

public record UpdateProfileRequest(String username, String email, String bio, String avatarUrl) {}
