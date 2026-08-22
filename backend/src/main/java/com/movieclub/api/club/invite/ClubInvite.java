package com.movieclub.api.club.invite;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "club_invites")
public class ClubInvite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "club_id", nullable = false) private Long clubId;
    @Column(nullable = false, unique = true, length = 96) private String token;
    @Column(name = "created_by", nullable = false) private Long createdBy;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "revoked_at") private Instant revokedAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    protected ClubInvite() {}
    public ClubInvite(Long clubId, String token, Long createdBy, Instant expiresAt) {
        this.clubId = clubId; this.token = token; this.createdBy = createdBy; this.expiresAt = expiresAt;
    }
    public Long getId(){return id;} public Long getClubId(){return clubId;} public String getToken(){return token;}
    public Long getCreatedBy(){return createdBy;} public Instant getExpiresAt(){return expiresAt;} public Instant getRevokedAt(){return revokedAt;} public Instant getCreatedAt(){return createdAt;}
    public boolean active(){return revokedAt == null && expiresAt.isAfter(Instant.now());}
    public void revoke(){this.revokedAt = Instant.now();}
}
