package com.movieclub.api.club.watchroom;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "watch_room_bans")
public class WatchRoomBan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "club_id", nullable = false) private Long clubId;
    @Column(name = "watch_night_id") private Long watchNightId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "banned_by", nullable = false) private Long bannedBy;
    @Column(length = 500) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    protected WatchRoomBan() {}
    public WatchRoomBan(Long clubId, Long watchNightId, Long userId, Long bannedBy, String reason) {
        this.clubId = clubId; this.watchNightId = watchNightId; this.userId = userId; this.bannedBy = bannedBy; this.reason = reason;
    }
    public Long getId(){return id;} public Long getClubId(){return clubId;} public Long getWatchNightId(){return watchNightId;}
    public Long getUserId(){return userId;} public Long getBannedBy(){return bannedBy;} public String getReason(){return reason;} public Instant getCreatedAt(){return createdAt;}
}
