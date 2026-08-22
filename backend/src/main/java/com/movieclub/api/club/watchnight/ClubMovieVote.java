package com.movieclub.api.club.watchnight;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "club_movie_votes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_nomination_user_vote",
                columnNames = {"nomination_id", "user_id"}
        )
)
public class ClubMovieVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nomination_id", nullable = false)
    private Long nominationId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ClubMovieVote() {}

    public ClubMovieVote(Long nominationId, Long userId) {
        this.nominationId = nominationId;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public Long getNominationId() { return nominationId; }
    public Long getUserId() { return userId; }
    public Instant getCreatedAt() { return createdAt; }
}
