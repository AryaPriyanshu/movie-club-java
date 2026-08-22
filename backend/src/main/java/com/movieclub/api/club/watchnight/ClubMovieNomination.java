package com.movieclub.api.club.watchnight;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "club_movie_nominations")
public class ClubMovieNomination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "club_id", nullable = false)
    private Long clubId;

    @Column(name = "tmdb_id", nullable = false)
    private Long tmdbId;

    @Column(name = "nominated_by", nullable = false)
    private Long nominatedBy;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(name = "poster_url", length = 1000)
    private String posterUrl;

    @Column(name = "release_date", length = 30)
    private String releaseDate;

    @Column(name = "tmdb_rating")
    private Double tmdbRating;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "archived_at")
    private Instant archivedAt;

    protected ClubMovieNomination() {}

    public ClubMovieNomination(
            Long clubId,
            Long tmdbId,
            Long nominatedBy,
            String title,
            String posterUrl,
            String releaseDate,
            Double tmdbRating
    ) {
        this.clubId = clubId;
        this.tmdbId = tmdbId;
        this.nominatedBy = nominatedBy;
        this.title = title;
        this.posterUrl = posterUrl;
        this.releaseDate = releaseDate;
        this.tmdbRating = tmdbRating;
    }

    public Long getId() { return id; }
    public Long getClubId() { return clubId; }
    public Long getTmdbId() { return tmdbId; }
    public Long getNominatedBy() { return nominatedBy; }
    public String getTitle() { return title; }
    public String getPosterUrl() { return posterUrl; }
    public String getReleaseDate() { return releaseDate; }
    public Double getTmdbRating() { return tmdbRating; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getArchivedAt() { return archivedAt; }
    public void archive() { if (archivedAt == null) archivedAt = Instant.now(); }
}
