package com.movieclub.api.club.watchroom;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WatchRoomBanRepository extends JpaRepository<WatchRoomBan, Long> {
    boolean existsByWatchNightIdAndUserId(Long watchNightId, Long userId);
    Optional<WatchRoomBan> findByWatchNightIdAndUserId(Long watchNightId, Long userId);
    List<WatchRoomBan> findByWatchNightIdOrderByCreatedAtDesc(Long watchNightId);
    void deleteByWatchNightIdAndUserId(Long watchNightId, Long userId);
}
