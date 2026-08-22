package com.movieclub.api.club.watchnight;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClubMovieVoteRepository
        extends JpaRepository<ClubMovieVote, Long> {

    long countByNominationId(Long nominationId);

    boolean existsByNominationIdAndUserId(
            Long nominationId,
            Long userId
    );

    void deleteByNominationIdAndUserId(
            Long nominationId,
            Long userId
    );
}
