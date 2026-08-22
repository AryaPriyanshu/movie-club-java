package com.movieclub.api.club;

public record CreateClubRequest(
        String name,
        String description,
        String visibility,
        String watchRoomAccess
) {}
