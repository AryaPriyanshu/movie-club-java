package com.movieclub.api.club;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClubMemberRepository extends JpaRepository<ClubMember, Long> {

    long countByClubId(Long clubId);

    boolean existsByClubIdAndUserId(Long clubId, Long userId);

    Optional<ClubMember> findByClubIdAndUserId(Long clubId, Long userId);

    List<ClubMember> findByUserIdOrderByJoinedAtDesc(Long userId);

    List<ClubMember> findByClubIdOrderByJoinedAtAsc(Long clubId);

    void deleteByClubIdAndUserId(Long clubId, Long userId);
}
