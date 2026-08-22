package com.movieclub.api.club.watchroom;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "watch_room_messages")
public class WatchRoomMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "club_id", nullable = false) private Long clubId;
    @Column(name = "watch_night_id") private Long watchNightId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false, length = 4000) private String body;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected WatchRoomMessage() {}
    public WatchRoomMessage(Long clubId, Long watchNightId, Long userId, String body) {
        this.clubId = clubId; this.watchNightId = watchNightId; this.userId = userId; this.body = body;
    }
    public Long getId() { return id; }
    public Long getClubId() { return clubId; }
    public Long getWatchNightId() { return watchNightId; }
    public Long getUserId() { return userId; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
