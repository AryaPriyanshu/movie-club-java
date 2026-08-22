package com.movieclub.api.tmdb;

import java.util.List;

public record MoviePage(
        int page,
        int totalPages,
        int totalResults,
        List<MovieCard> movies
) {
}
