package com.movieclub.api.club.invite;

import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.club.*;
import com.movieclub.api.notification.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class ClubInviteService {
    private static final Duration INVITE_LIFETIME = Duration.ofDays(7);
    private final ClubInviteRepository invites;
    private final ClubRepository clubs;
    private final ClubMemberRepository members;
    private final UserRepository users;
    private final NotificationService notifications;
    private final SecureRandom secureRandom = new SecureRandom();

    public ClubInviteService(ClubInviteRepository invites, ClubRepository clubs, ClubMemberRepository members, UserRepository users, NotificationService notifications) {
        this.invites = invites; this.clubs = clubs; this.members = members; this.users = users; this.notifications = notifications;
    }

    @Transactional
    public InviteResponse create(Long clubId, Long userId) {
        Club club = club(clubId);
        requireInviteManager(club, userId);
        ClubInvite invite = invites.findFirstByClubIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(clubId, Instant.now())
                .orElseGet(() -> invites.save(new ClubInvite(clubId, token(), userId, Instant.now().plus(INVITE_LIFETIME))));
        return response(invite, club);
    }

    public InvitePreviewResponse preview(String token) {
        ClubInvite invite = invite(token);
        Club club = club(invite.getClubId());
        return new InvitePreviewResponse(club.getId(), club.getName(), club.getSlug(), club.getDescription(), members.countByClubId(club.getId()), invite.getExpiresAt(), invite.active());
    }

    @Transactional
    public InvitePreviewResponse accept(String token, Long userId) {
        ClubInvite invite = invite(token);
        if (!invite.active()) throw new ResponseStatusException(HttpStatus.GONE, "This invite link has expired or was revoked");
        Club club = club(invite.getClubId());
        ClubMember membership = members.findByClubIdAndUserId(club.getId(), userId).orElse(null);
        if (membership == null) {
            members.save(new ClubMember(club.getId(), userId, "MEMBER", true));
            String username = users.findById(userId).map(u -> u.getUsername()).orElse("A new member");
            notifications.notifyUser(club.getCreatedBy(), "CLUB_JOIN", username + " joined " + club.getName(), "They joined using your club invite link.", "/clubs/" + club.getSlug());
        } else if (!membership.isJoinedViaInvite()) {
            membership.markInvited();
            members.save(membership);
        }
        return new InvitePreviewResponse(club.getId(), club.getName(), club.getSlug(), club.getDescription(), members.countByClubId(club.getId()), invite.getExpiresAt(), true);
    }

    @Transactional
    public void revoke(Long clubId, Long inviteId, Long userId) {
        Club club = club(clubId); requireInviteManager(club, userId);
        ClubInvite invite = invites.findById(inviteId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found"));
        if (!invite.getClubId().equals(clubId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found");
        invite.revoke(); invites.save(invite);
    }

    private void requireInviteManager(Club club, Long userId) {
        if (club.getCreatedBy().equals(userId)) return;
        String role = members.findByClubIdAndUserId(club.getId(), userId).map(ClubMember::getRole).orElse("");
        if (!"MODERATOR".equals(role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the club owner or a moderator can create invites");
    }
    private Club club(Long id){return clubs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Club not found"));}
    private ClubInvite invite(String token){return invites.findByToken(token).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Invite link not found"));}
    private InviteResponse response(ClubInvite i,Club c){return new InviteResponse(i.getId(),c.getId(),c.getName(),c.getSlug(),i.getToken(),i.getExpiresAt(),i.getCreatedAt());}
    private String token(){byte[] bytes=new byte[24];secureRandom.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
}
