package com.movieclub.api.watchlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {

    List<WatchlistItem> findByUserIdOrderByAddedAtDesc(Long userId);

    Optional<WatchlistItem> findByUserIdAndTmdbId(Long userId, Long tmdbId);

    boolean existsByUserIdAndTmdbId(Long userId, Long tmdbId);

    void deleteByUserIdAndTmdbId(Long userId, Long tmdbId);
}
