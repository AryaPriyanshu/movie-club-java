package com.movieclub.api.club;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "club_members", uniqueConstraints = @UniqueConstraint(name = "uk_club_member", columnNames = {"club_id", "user_id"}))
public class ClubMember {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "club_id", nullable = false)
    private Long clubId;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(nullable = false, length = 20)
    private String role;
    @Column(name = "joined_via_invite", nullable = false)
    private boolean joinedViaInvite;
    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt = Instant.now();

    protected ClubMember() {}

    public ClubMember(Long clubId, Long userId, String role) {
        this(clubId, userId, role, false);
    }

    public ClubMember(Long clubId, Long userId, String role, boolean joinedViaInvite) {
        this.clubId = clubId;
        this.userId = userId;
        this.role = role;
        this.joinedViaInvite = joinedViaInvite;
    }

    public Long getId() { return id; }
    public Long getClubId() { return clubId; }
    public Long getUserId() { return userId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isJoinedViaInvite() { return joinedViaInvite; }
    public void markInvited() { this.joinedViaInvite = true; }
    public Instant getJoinedAt() { return joinedAt; }
}
