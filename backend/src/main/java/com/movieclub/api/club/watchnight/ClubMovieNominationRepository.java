package com.movieclub.api.club.watchnight;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClubMovieNominationRepository extends JpaRepository<ClubMovieNomination, Long> {
    List<ClubMovieNomination> findByClubIdAndArchivedAtIsNullOrderByCreatedAtDesc(Long clubId);
    Optional<ClubMovieNomination> findByClubIdAndTmdbIdAndArchivedAtIsNull(Long clubId, Long tmdbId);
}
