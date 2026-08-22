package com.movieclub.api.watchlist;

import java.time.Instant;

public record WatchlistResponse(
        Long id,
        Long tmdbId,
        String title,
        String posterUrl,
        String releaseDate,
        Double tmdbRating,
        Instant addedAt
) {
    public static WatchlistResponse from(WatchlistItem item) {
        return new WatchlistResponse(
                item.getId(),
                item.getTmdbId(),
                item.getTitle(),
                item.getPosterUrl(),
                item.getReleaseDate(),
                item.getTmdbRating(),
                item.getAddedAt()
        );
    }
}
