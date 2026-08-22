package com.movieclub.api.watchlist;

import com.movieclub.api.tmdb.MovieCard;
import com.movieclub.api.tmdb.TmdbService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WatchlistService {

    private final WatchlistRepository repository;
    private final TmdbService tmdbService;

    public WatchlistService(
            WatchlistRepository repository,
            TmdbService tmdbService
    ) {
        this.repository = repository;
        this.tmdbService = tmdbService;
    }

    public List<WatchlistResponse> getWatchlist(Long userId) {
        return repository.findByUserIdOrderByAddedAtDesc(userId)
                .stream()
                .map(WatchlistResponse::from)
                .toList();
    }

    public WatchlistResponse add(Long userId, Long tmdbId) {
        return repository.findByUserIdAndTmdbId(userId, tmdbId)
                .map(WatchlistResponse::from)
                .orElseGet(() -> {
                    MovieCard movie = tmdbService.getMovie(tmdbId);

                    WatchlistItem saved = repository.save(
                            new WatchlistItem(
                                    userId,
                                    movie.tmdbId(),
                                    movie.title(),
                                    movie.posterUrl(),
                                    movie.releaseDate(),
                                    movie.tmdbRating()
                            )
                    );

                    return WatchlistResponse.from(saved);
                });
    }

    @Transactional
    public void remove(Long userId, Long tmdbId) {
        repository.deleteByUserIdAndTmdbId(userId, tmdbId);
    }
}
