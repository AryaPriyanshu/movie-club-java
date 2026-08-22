package com.movieclub.api.club.watchnight;

import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.club.ClubMemberRepository;
import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.club.watchroom.WatchRoomWebSocketHandler;
import com.movieclub.api.notification.NotificationService;
import com.movieclub.api.tmdb.TmdbService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClubWatchNightServiceTest {
    private static final long CLUB_ID = 7L;
    private static final long USER_ID = 11L;

    private ClubWatchNightService service;

    @BeforeEach
    void setUp() {
        ClubRepository clubs = mock(ClubRepository.class);
        ClubMemberRepository members = mock(ClubMemberRepository.class);
        ClubMovieNominationRepository nominations = mock(ClubMovieNominationRepository.class);
        ClubMovieVoteRepository votes = mock(ClubMovieVoteRepository.class);
        ClubWatchNightRepository watchNights = mock(ClubWatchNightRepository.class);
        ClubWatchNightRatingRepository ratings = mock(ClubWatchNightRatingRepository.class);

        when(clubs.existsById(CLUB_ID)).thenReturn(true);
        when(members.existsByClubIdAndUserId(CLUB_ID, USER_ID)).thenReturn(true);
        when(watchNights.findFirstByClubIdAndStatusOrderByCreatedAtDesc(CLUB_ID, "SCHEDULED"))
                .thenReturn(Optional.of(mock(ClubWatchNight.class)));

        service = new ClubWatchNightService(
                clubs,
                members,
                nominations,
                votes,
                watchNights,
                ratings,
                mock(UserRepository.class),
                mock(TmdbService.class),
                mock(NotificationService.class),
                mock(WatchRoomWebSocketHandler.class),
                6
        );
    }

    @Test
    void rejectsNewNominationAfterWatchNightIsScheduled() {
        assertBallotClosed(() -> service.nominate(CLUB_ID, USER_ID, 603L));
    }

    @Test
    void rejectsVoteFromStaleBallotAfterWatchNightIsScheduled() {
        assertBallotClosed(() -> service.vote(CLUB_ID, 19L, USER_ID));
    }

    @Test
    void rejectsVoteRemovalFromStaleBallotAfterWatchNightIsScheduled() {
        assertBallotClosed(() -> service.removeVote(CLUB_ID, 19L, USER_ID));
    }

    private void assertBallotClosed(Runnable action) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Voting is closed because a Watch Night has already been scheduled.", error.getReason());
    }
}
