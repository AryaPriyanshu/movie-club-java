package com.movieclub.api.watchlist;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "watchlist_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_watchlist_user_movie",
                columnNames = {"user_id", "tmdb_id"}
        )
)
public class WatchlistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "tmdb_id", nullable = false)
    private Long tmdbId;

    @Column(nullable = false)
    private String title;

    @Column(name = "poster_url", length = 1000)
    private String posterUrl;

    @Column(name = "release_date")
    private String releaseDate;

    @Column(name = "tmdb_rating")
    private Double tmdbRating;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt = Instant.now();

    protected WatchlistItem() {}

    public WatchlistItem(
            Long userId,
            Long tmdbId,
            String title,
            String posterUrl,
            String releaseDate,
            Double tmdbRating
    ) {
        this.userId = userId;
        this.tmdbId = tmdbId;
        this.title = title;
        this.posterUrl = posterUrl;
        this.releaseDate = releaseDate;
        this.tmdbRating = tmdbRating;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getTmdbId() { return tmdbId; }
    public String getTitle() { return title; }
    public String getPosterUrl() { return posterUrl; }
    public String getReleaseDate() { return releaseDate; }
    public Double getTmdbRating() { return tmdbRating; }
    public Instant getAddedAt() { return addedAt; }
}
