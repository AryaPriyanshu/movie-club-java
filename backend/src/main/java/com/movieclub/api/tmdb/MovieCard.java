package com.movieclub.api.tmdb;

public record MovieCard(
        Long tmdbId,
        String title,
        String overview,
        String posterUrl,
        String backdropUrl,
        String releaseDate,
        Double tmdbRating,
        Integer tmdbVoteCount,
        Double popularity,
        String originalLanguage
) {
}
