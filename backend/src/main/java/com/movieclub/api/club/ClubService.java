package com.movieclub.api.club;

import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.notification.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class ClubService {
    private final ClubRepository clubRepository;
    private final ClubMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;

    public ClubService(ClubRepository clubRepository, ClubMemberRepository memberRepository,
                       UserRepository userRepository, NotificationService notifications) {
        this.clubRepository = clubRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    public List<ClubResponse> list() {
        return clubRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(club -> Club.VISIBILITY_PUBLIC.equals(club.getVisibility()))
                .map(this::toResponse).toList();
    }

    public ClubResponse get(Long id, Long viewerId) {
        Club club = findClub(id);
        requireCanView(club, viewerId);
        return toResponse(club);
    }

    public ClubResponse getBySlug(String slug, Long viewerId) {
        Club club = clubRepository.findBySlug(slug).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
        requireCanView(club, viewerId);
        return toResponse(club);
    }

    @Transactional
    public ClubResponse create(Long userId, CreateClubRequest request) {
        String name = cleanName(request.name());
        String description = cleanDescription(request.description());
        String visibility = normalizeVisibility(request.visibility());
        String roomAccess = normalizeRoomAccess(request.watchRoomAccess());
        validateClub(name, description);
        if (clubRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A club with that name already exists");
        }

        Club saved = clubRepository.save(new Club(name, uniqueSlug(name), description, userId, visibility, roomAccess));
        memberRepository.save(new ClubMember(saved.getId(), userId, "OWNER", true));
        return toResponse(saved);
    }

    @Transactional
    public ClubResponse update(Long userId, Long clubId, UpdateClubRequest request) {
        Club club = findClub(clubId);
        ensureOwner(club, userId);
        String name = cleanName(request.name());
        String description = cleanDescription(request.description());
        String visibility = request.visibility() == null ? club.getVisibility() : normalizeVisibility(request.visibility());
        String roomAccess = request.watchRoomAccess() == null ? club.getWatchRoomAccess() : normalizeRoomAccess(request.watchRoomAccess());
        validateClub(name, description);
        if (clubRepository.existsByNameIgnoreCaseAndIdNot(name, clubId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A club with that name already exists");
        }
        club.update(name, description, visibility, roomAccess);
        return toResponse(clubRepository.save(club));
    }

    @Transactional
    public void delete(Long userId, Long clubId) {
        Club club = findClub(clubId);
        ensureOwner(club, userId);
        clubRepository.delete(club);
    }

    @Transactional
    public ClubResponse join(Long userId, Long clubId) {
        Club club = findClub(clubId);
        if (Club.VISIBILITY_INVITE_ONLY.equals(club.getVisibility())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This club is invite-only. Use an invite link from the club owner or a moderator.");
        }
        if (!memberRepository.existsByClubIdAndUserId(clubId, userId)) {
            memberRepository.save(new ClubMember(clubId, userId, "MEMBER", false));
            notifyJoined(club, userId, false);
        }
        return toResponse(club);
    }

    @Transactional
    public void leave(Long userId, Long clubId) {
        ClubMember membership = memberRepository.findByClubIdAndUserId(clubId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You are not a member of this club"));
        if ("OWNER".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Club owners cannot leave their own club");
        }
        memberRepository.deleteByClubIdAndUserId(clubId, userId);
    }

    public List<ClubResponse> mine(Long userId) {
        return memberRepository.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .map(member -> findClub(member.getClubId())).map(this::toResponse).toList();
    }

    public boolean canView(Long clubId, Long viewerId) {
        Club club = findClub(clubId);
        return Club.VISIBILITY_PUBLIC.equals(club.getVisibility()) ||
                (viewerId != null && memberRepository.existsByClubIdAndUserId(clubId, viewerId));
    }

    public void requireCanView(Long clubId, Long viewerId) {
        requireCanView(findClub(clubId), viewerId);
    }

    public void requireCanView(Club club, Long viewerId) {
        if (Club.VISIBILITY_PUBLIC.equals(club.getVisibility())) return;
        if (viewerId != null && memberRepository.existsByClubIdAndUserId(club.getId(), viewerId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This club is private and invite-only");
    }

    private void notifyJoined(Club club, Long userId, boolean viaInvite) {
        if (club.getCreatedBy().equals(userId)) return;
        String username = userRepository.findById(userId).map(u -> u.getUsername()).orElse("A new member");
        notifications.notifyUser(club.getCreatedBy(), "CLUB_JOIN", username + " joined " + club.getName(),
                viaInvite ? "They joined using your club invite link." : "Your club has a new member.",
                "/clubs/" + club.getSlug());
    }

    private String cleanName(String value) { return value == null ? "" : value.trim(); }
    private String cleanDescription(String value) { return value == null ? "" : value.trim(); }

    private String normalizeVisibility(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : Club.VISIBILITY_PUBLIC;
        if (!List.of(Club.VISIBILITY_PUBLIC, Club.VISIBILITY_INVITE_ONLY).contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Club visibility must be PUBLIC or INVITE_ONLY");
        }
        return normalized;
    }

    private String normalizeRoomAccess(String value) {
        String normalized = StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : Club.ROOM_MEMBERS;
        if (!List.of(Club.ROOM_MEMBERS, Club.ROOM_INVITE_ONLY).contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Watch Room access must be MEMBERS or INVITE_ONLY");
        }
        return normalized;
    }

    private void validateClub(String name, String description) {
        if (name.length() < 3 || name.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Club name must be between 3 and 100 characters");
        }
        if (!StringUtils.hasText(description) || description.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Club description must be between 1 and 1000 characters");
        }
    }

    private Club findClub(Long id) {
        return clubRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
    }

    private void ensureOwner(Club club, Long userId) {
        if (!club.getCreatedBy().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the club owner can do that");
        }
    }

    private ClubResponse toResponse(Club club) {
        return new ClubResponse(club.getId(), club.getName(), club.getSlug(), club.getDescription(),
                memberRepository.countByClubId(club.getId()), club.getCreatedBy(), club.getVisibility(),
                club.getWatchRoomAccess(), club.getCreatedAt());
    }

    private String uniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (!StringUtils.hasText(base)) base = "club";
        String slug = base;
        int suffix = 2;
        while (clubRepository.existsBySlug(slug)) slug = base + "-" + suffix++;
        return slug;
    }
}
