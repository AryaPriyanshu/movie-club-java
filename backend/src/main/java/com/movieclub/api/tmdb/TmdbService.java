package com.movieclub.api.tmdb;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TmdbService {
    private final RestClient restClient;
    private final TmdbProperties properties;

    public TmdbService(TmdbProperties properties) {
        this.properties = properties;
        if (!StringUtils.hasText(properties.bearerToken())) {
            throw new IllegalStateException(
                    "TMDB_BEARER_TOKEN is not configured. Set it before starting Movie Club."
            );
        }
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.bearerToken())
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .build();
    }

    public MoviePage search(String query, int page) {
        if (!StringUtils.hasText(query)) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        return fetchPage("/search/movie", query.trim(), page);
    }

    public List<MovieCard> suggest(String query) {
        if (!StringUtils.hasText(query)) {
            return List.of();
        }

        String cleanQuery = query.trim();
        String normalizedQuery = normalize(cleanQuery);

        if (normalizedQuery.length() < 3) {
            return List.of();
        }

        /*
         * Autocomplete is different from a normal TMDB search.
         *
         * TMDB can rank literal short-prefix matches strangely, so we
         * collect several pages concurrently and then apply a small,
         * predictable autocomplete ranking.
         */
        var page1 =
                java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> search(cleanQuery, 1)
                );

        var page2 =
                java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> search(cleanQuery, 2)
                );

        var page3 =
                java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> search(cleanQuery, 3)
                );

        var page4 =
                java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> search(cleanQuery, 4)
                );

        var page5 =
                java.util.concurrent.CompletableFuture.supplyAsync(
                        () -> search(cleanQuery, 5)
                );

        java.util.concurrent.CompletableFuture.allOf(
                page1,
                page2,
                page3,
                page4,
                page5
        ).join();

        Map<Long, MovieCard> unique = new LinkedHashMap<>();

        for (MoviePage page : List.of(
                page1.join(),
                page2.join(),
                page3.join(),
                page4.join(),
                page5.join()
        )) {
            for (MovieCard movie : page.movies()) {
                unique.put(movie.tmdbId(), movie);
            }
        }

        return unique.values()
                .stream()
                .map(movie ->
                        scoreSuggestion(
                                movie,
                                normalizedQuery
                        )
                )
                .filter(java.util.Objects::nonNull)
                .sorted(
                        Comparator.comparingDouble(
                                        ScoredMovie::score
                                )
                                .reversed()
                                .thenComparing(
                                        Comparator.comparingLong(
                                                        ScoredMovie::votes
                                                )
                                                .reversed()
                                )
                                .thenComparing(
                                        Comparator.comparingDouble(
                                                        ScoredMovie::popularity
                                                )
                                                .reversed()
                                )
                )
                .limit(8)
                .map(ScoredMovie::movie)
                .toList();
    }

    private ScoredMovie scoreSuggestion(
            MovieCard movie,
            String query
    ) {
        if (!StringUtils.hasText(movie.title())) {
            return null;
        }

        String title = normalize(movie.title());

        String[] words =
                title.split("[\\s:()\\[\\]–—\\-]+");

        boolean exact =
                title.equals(query);

        boolean startsWith =
                title.startsWith(query);

        boolean wordStartsWith = false;

        for (String word : words) {
            if (word.startsWith(query)) {
                wordStartsWith = true;
                break;
            }
        }

        /*
         * Autocomplete should complete what the user is typing.
         * Arbitrary substring matches are deliberately excluded.
         */
        if (!exact && !startsWith && !wordStartsWith) {
            return null;
        }

        long votes =
                movie.tmdbVoteCount() == null
                        ? 0
                        : Math.max(
                                movie.tmdbVoteCount(),
                                0
                        );

        double popularity =
                movie.popularity() == null
                        ? 0
                        : Math.max(
                                movie.popularity(),
                                0
                        );

        double rating =
                movie.tmdbRating() == null
                        ? 0
                        : Math.max(
                                movie.tmdbRating(),
                                0
                        );

        boolean english =
                "en".equalsIgnoreCase(
                        movie.originalLanguage()
                );

        /*
         * Remove obscure foreign-language prefix collisions.
         *
         * Important international movies remain eligible when they
         * have substantial TMDB engagement.
         */
        if (
                !english &&
                !exact &&
                votes < 1500 &&
                popularity < 25
        ) {
            return null;
        }

        double matchScore;

        if (exact) {
            matchScore = 1000;
        } else if (startsWith) {
            matchScore = 700;
        } else {
            matchScore = 600;
        }

        /*
         * Audience recognition matters strongly for autocomplete.
         * log10 prevents huge vote counts from dominating everything.
         */
        double recognitionScore =
                Math.log10(votes + 1) * 120
                        + Math.min(
                                popularity,
                                500
                        ) * 1.25
                        + rating * 10;

        /*
         * This is a preference rather than an English-only rule.
         */
        double languageScore =
                english ? 150 : 0;

        return new ScoredMovie(
                movie,
                matchScore
                        + recognitionScore
                        + languageScore,
                votes,
                popularity,
                rating
        );
    }

    private String normalize(String value) {
        return value
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private record ScoredMovie(
            MovieCard movie,
            double score,
            long votes,
            double popularity,
            double rating
    ) {}

public MoviePage popular(int page) {
        return fetchPage("/movie/popular", null, page);
    }

    public MoviePage topRated(int page) {
        return fetchPage("/movie/top_rated", null, page);
    }

    public MovieCard getMovie(long tmdbId) {
        try {
            TmdbMovie movie = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/movie/{id}")
                            .queryParam("language", "en-US")
                            .build(tmdbId))
                    .retrieve()
                    .body(TmdbMovie.class);
            if (movie == null) {
                throw new TmdbUnavailableException("TMDB returned an empty response");
            }
            return toCard(movie);
        } catch (RestClientException ex) {
            throw new TmdbUnavailableException("Unable to retrieve movie details from TMDB", ex);
        }
    }

    private MoviePage fetchPage(String path, String query, int page) {
        int safePage = Math.max(page, 1);
        try {
            TmdbMoviePage response = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .path(path)
                                .queryParam("language", "en-US")
                                .queryParam("page", safePage)
                                .queryParam("include_adult", false);
                        if (query != null) {
                            builder.queryParam("query", query);
                        }
                        return builder.build();
                    })
                    .retrieve()
                    .body(TmdbMoviePage.class);
            if (response == null) {
                throw new TmdbUnavailableException("TMDB returned an empty response");
            }
            List<MovieCard> movies = response.results() == null
                    ? List.of()
                    : response.results().stream().map(this::toCard).toList();
            return new MoviePage(response.page(), response.totalPages(), response.totalResults(), movies);
        } catch (RestClientException ex) {
            throw new TmdbUnavailableException("Unable to retrieve movies from TMDB", ex);
        }
    }

    private MovieCard toCard(TmdbMovie movie) {
        return new MovieCard(
                movie.id(),
                movie.title(),
                movie.overview(),
                imageUrl(movie.posterPath()),
                imageUrl(movie.backdropPath()),
                movie.releaseDate(),
                movie.voteAverage(),
                movie.voteCount(),
                movie.popularity(),
                movie.originalLanguage()
        );
    }

    private String imageUrl(String path) {
        if (!StringUtils.hasText(path)) {
            return null;
        }
        return properties.imageBaseUrl() + path;
    }
}
