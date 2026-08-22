package com.movieclub.api.club;

public record UpdateClubRequest(
        String name,
        String description,
        String visibility,
        String watchRoomAccess
) {}
