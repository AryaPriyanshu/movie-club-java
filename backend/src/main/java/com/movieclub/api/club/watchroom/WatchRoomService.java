package com.movieclub.api.club.watchroom;

import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.club.Club;
import com.movieclub.api.club.ClubMember;
import com.movieclub.api.club.ClubMemberRepository;
import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.club.watchnight.ClubWatchNight;
import com.movieclub.api.club.watchnight.ClubWatchNightRepository;
import com.movieclub.api.moderation.ContentModerationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class WatchRoomService {
    private final WatchRoomMessageRepository messages;
    private final UserRepository users;
    private final ClubMemberRepository members;
    private final ClubRepository clubs;
    private final ClubWatchNightRepository watchNights;
    private final WatchRoomBanRepository bans;
    private final ContentModerationService moderation;

    public WatchRoomService(WatchRoomMessageRepository messages, UserRepository users, ClubMemberRepository members,
                            ClubRepository clubs, ClubWatchNightRepository watchNights, WatchRoomBanRepository bans,
                            ContentModerationService moderation) {
        this.messages=messages; this.users=users; this.members=members; this.clubs=clubs; this.watchNights=watchNights;
        this.bans=bans; this.moderation=moderation;
    }

    public List<WatchRoomMessageResponse> history(Long clubId, Long watchNightId, Long userId) {
        requireRoomAccess(clubId, watchNightId, userId);
        List<WatchRoomMessage> found = new ArrayList<>(messages.findTop100ByWatchNightIdOrderByCreatedAtDesc(watchNightId));
        Collections.reverse(found);
        return found.stream().map(this::response).toList();
    }

    public WatchRoomMessageResponse save(Long clubId, Long watchNightId, Long userId, String body) {
        requireRoomAccess(clubId, watchNightId, userId);
        String clean=body==null?"":body.trim();
        if(clean.isBlank()||clean.length()>4000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Chat message must be between 1 and 4000 characters");
        moderation.requireAllowed(clean);
        return response(messages.save(new WatchRoomMessage(clubId,watchNightId,userId,clean)));
    }

    public ClubWatchNight requireActiveWatchNight(Long clubId, Long watchNightId) {
        ClubWatchNight event = watchNights.findById(watchNightId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Watch Night room not found"));
        if (!event.getClubId().equals(clubId) || !("SCHEDULED".equals(event.getStatus()) || "LIVE".equals(event.getStatus()))) {
            throw new ResponseStatusException(HttpStatus.GONE, "This Watch Night room has ended");
        }
        return event;
    }

    public void requireMember(Long clubId, Long userId) {
        if(!members.existsByClubIdAndUserId(clubId,userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Join this club before entering its Watch Room");
    }

    public void requireRoomAccess(Long clubId, Long watchNightId, Long userId) {
        requireActiveWatchNight(clubId, watchNightId);
        requireMember(clubId,userId);
        requireNotBanned(watchNightId,userId);
        Club club = club(clubId);
        if (!Club.ROOM_INVITE_ONLY.equals(club.getWatchRoomAccess())) return;
        if (club.getCreatedBy().equals(userId)) return;
        ClubMember membership = members.findByClubIdAndUserId(clubId,userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,"Join this club before entering its Watch Room"));
        if ("MODERATOR".equals(membership.getRole()) || membership.isJoinedViaInvite()) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This Watch Room is invite-only. Ask the host for a club invite link to unlock room access.");
    }

    public void requireNotBanned(Long watchNightId, Long userId) {
        if(bans.existsByWatchNightIdAndUserId(watchNightId,userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You are banned from this Watch Night room");
    }

    public String roleFor(Long clubId, Long userId) {
        Club club = club(clubId);
        if(club.getCreatedBy().equals(userId)) return "HOST";
        return members.findByClubIdAndUserId(clubId,userId).map(ClubMember::getRole)
                .map(role -> "MODERATOR".equals(role) ? "MODERATOR" : "MEMBER").orElse("MEMBER");
    }

    public boolean canModerate(Long clubId, Long userId) {
        String role = roleFor(clubId,userId);
        return "HOST".equals(role) || "MODERATOR".equals(role);
    }

    public void requireCanModerate(Long clubId, Long actorId) {
        if(!canModerate(clubId,actorId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the host or a moderator can do that");
    }

    public void validateModerationTarget(Long clubId, Long actorId, Long targetId) {
        requireCanModerate(clubId, actorId);
        if(actorId.equals(targetId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot moderate yourself");
        String actorRole=roleFor(clubId,actorId), targetRole=roleFor(clubId,targetId);
        if("HOST".equals(targetRole)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"The host cannot be removed from their room");
        if("MODERATOR".equals(actorRole) && "MODERATOR".equals(targetRole)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Moderators cannot remove other moderators");
    }

    @Transactional
    public void ban(Long clubId, Long watchNightId, Long actorId, Long targetId, String reason) {
        requireActiveWatchNight(clubId, watchNightId);
        validateModerationTarget(clubId,actorId,targetId);
        requireMember(clubId,targetId);
        if(!bans.existsByWatchNightIdAndUserId(watchNightId,targetId)) {
            String clean=reason==null?"":reason.trim(); if(clean.length()>500) clean=clean.substring(0,500);
            bans.save(new WatchRoomBan(clubId,watchNightId,targetId,actorId,clean));
        }
    }

    @Transactional
    public void setModerator(Long clubId, Long actorId, Long targetId, boolean moderator) {
        if(!"HOST".equals(roleFor(clubId,actorId))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the host can manage moderators");
        if(actorId.equals(targetId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"The host already has full room permissions");
        ClubMember membership=members.findByClubIdAndUserId(clubId,targetId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Member not found"));
        membership.setRole(moderator?"MODERATOR":"MEMBER"); members.save(membership);
    }

    @Transactional
    public void unban(Long clubId, Long watchNightId, Long actorId, Long targetId) {
        requireActiveWatchNight(clubId, watchNightId);
        requireCanModerate(clubId,actorId);
        bans.deleteByWatchNightIdAndUserId(watchNightId,targetId);
    }

    public List<java.util.Map<String,Object>> bannedMembers(Long clubId, Long watchNightId, Long actorId) {
        requireActiveWatchNight(clubId, watchNightId);
        requireCanModerate(clubId,actorId);
        return bans.findByWatchNightIdOrderByCreatedAtDesc(watchNightId).stream().map(b -> java.util.Map.<String,Object>of(
                "userId",b.getUserId(), "username",users.findById(b.getUserId()).map(u->u.getUsername()).orElse("Member"), "createdAt",b.getCreatedAt().toString()
        )).toList();
    }

    private Club club(Long id){return clubs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Club not found"));}
    private WatchRoomMessageResponse response(WatchRoomMessage m) {
        String username=users.findById(m.getUserId()).map(u->u.getUsername()).orElse("Member");
        return new WatchRoomMessageResponse(m.getId(),m.getClubId(),m.getUserId(),username,m.getBody(),m.getCreatedAt());
    }
}
