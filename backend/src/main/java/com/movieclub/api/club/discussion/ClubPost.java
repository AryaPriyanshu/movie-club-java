package com.movieclub.api.club.discussion;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "club_posts")
public class ClubPost {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "club_id", nullable = false) private Long clubId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false, length = 180) private String title;
    @Column(nullable = false, columnDefinition = "TEXT") private String body;
    @Column(nullable = false) private boolean spoiler;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    @Column(name = "updated_at") private Instant updatedAt;
    protected ClubPost() {}
    public ClubPost(Long clubId, Long userId, String title, String body, boolean spoiler) {
        this.clubId = clubId; this.userId = userId; this.title = title; this.body = body; this.spoiler = spoiler;
    }
    public void update(String title, String body, boolean spoiler) {
        this.title = title; this.body = body; this.spoiler = spoiler; this.updatedAt = Instant.now();
    }
    public Long getId() { return id; }
    public Long getClubId() { return clubId; }
    public Long getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public boolean isSpoiler() { return spoiler; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
