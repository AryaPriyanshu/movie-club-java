package com.movieclub.api.club.watchnight;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClubWatchNightRatingRepository extends JpaRepository<ClubWatchNightRating,Long> {
    List<ClubWatchNightRating> findByWatchNightId(Long watchNightId);
    Optional<ClubWatchNightRating> findByWatchNightIdAndUserId(Long watchNightId,Long userId);
    List<ClubWatchNightRating> findByUserIdOrderByUpdatedAtDesc(Long userId);
}
