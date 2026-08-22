package com.movieclub.api.club.invite;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;

public interface ClubInviteRepository extends JpaRepository<ClubInvite, Long> {
    Optional<ClubInvite> findByToken(String token);
    Optional<ClubInvite> findFirstByClubIdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(Long clubId, Instant now);
}
