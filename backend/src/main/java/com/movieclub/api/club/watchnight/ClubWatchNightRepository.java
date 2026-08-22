package com.movieclub.api.club.watchnight;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClubWatchNightRepository extends JpaRepository<ClubWatchNight, Long> {
    Optional<ClubWatchNight> findFirstByClubIdAndStatusOrderByCreatedAtDesc(Long clubId, String status);
    Optional<ClubWatchNight> findFirstByClubIdAndStatusInOrderByCreatedAtDesc(Long clubId, Collection<String> statuses);
    List<ClubWatchNight> findByClubIdAndStatusOrderByScheduledForDesc(Long clubId, String status);
    List<ClubWatchNight> findByStatusAndScheduledForBetweenAndReminderSentAtIsNull(String status, Instant from, Instant to);
    List<ClubWatchNight> findByStatusIn(Collection<String> statuses);
}
