package com.movieclub.api.club.watchroom;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WatchRoomMessageRepository extends JpaRepository<WatchRoomMessage, Long> {
    List<WatchRoomMessage> findTop100ByWatchNightIdOrderByCreatedAtDesc(Long watchNightId);
}
