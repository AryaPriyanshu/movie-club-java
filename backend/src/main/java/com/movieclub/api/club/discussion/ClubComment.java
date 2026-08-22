package com.movieclub.api.club.discussion;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "club_comments")
public class ClubComment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "post_id", nullable = false) private Long postId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false, columnDefinition = "TEXT") private String body;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    @Column(name = "updated_at") private Instant updatedAt;
    protected ClubComment() {}
    public ClubComment(Long postId, Long userId, String body) { this.postId = postId; this.userId = userId; this.body = body; }
    public void update(String body) { this.body = body; this.updatedAt = Instant.now(); }
    public Long getId() { return id; }
    public Long getPostId() { return postId; }
    public Long getUserId() { return userId; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
