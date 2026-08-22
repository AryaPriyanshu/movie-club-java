package com.movieclub.api.club.watchnight;

import com.movieclub.api.auth.User;
import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.club.Club;
import com.movieclub.api.club.ClubMemberRepository;
import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.notification.NotificationService;
import com.movieclub.api.club.watchroom.WatchRoomWebSocketHandler;
import com.movieclub.api.tmdb.MovieCard;
import com.movieclub.api.tmdb.TmdbService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class ClubWatchNightService {
    private static final Set<String> REACTIONS = Set.of("LOVED","GOOD","MEH","NOT_FOR_ME");
    private static final List<String> ACTIVE_STATUSES = List.of("SCHEDULED","LIVE");

    private final ClubRepository clubRepository;
    private final ClubMemberRepository memberRepository;
    private final ClubMovieNominationRepository nominationRepository;
    private final ClubMovieVoteRepository voteRepository;
    private final ClubWatchNightRepository watchNightRepository;
    private final ClubWatchNightRatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final TmdbService tmdbService;
    private final NotificationService notifications;
    private final WatchRoomWebSocketHandler watchRooms;
    private final Duration liveWindow;

    public ClubWatchNightService(ClubRepository clubRepository, ClubMemberRepository memberRepository,
                                 ClubMovieNominationRepository nominationRepository, ClubMovieVoteRepository voteRepository,
                                 ClubWatchNightRepository watchNightRepository, ClubWatchNightRatingRepository ratingRepository,
                                 UserRepository userRepository, TmdbService tmdbService, NotificationService notifications,
                                 WatchRoomWebSocketHandler watchRooms,
                                 @Value("${movieclub.watch-night.live-window-hours:6}") long liveWindowHours) {
        this.clubRepository=clubRepository; this.memberRepository=memberRepository; this.nominationRepository=nominationRepository;
        this.voteRepository=voteRepository; this.watchNightRepository=watchNightRepository; this.ratingRepository=ratingRepository;
        this.userRepository=userRepository; this.tmdbService=tmdbService; this.notifications=notifications; this.watchRooms=watchRooms;
        this.liveWindow=Duration.ofHours(Math.max(1, liveWindowHours));
    }

    @Transactional
    public List<NominationResponse> list(Long clubId, Long currentUserId) {
        Club club = findClub(clubId);
        requireCanView(clubId,currentUserId);
        ClubWatchNight active = watchNightRepository.findFirstByClubIdAndStatusInOrderByCreatedAtDesc(clubId, ACTIVE_STATUSES).orElse(null);
        if (active != null) refreshLifecycle(club, active, Instant.now());
        return nominationRepository.findByClubIdAndArchivedAtIsNullOrderByCreatedAtDesc(clubId).stream().map(item -> toResponse(item,currentUserId))
                .sorted(Comparator.comparingLong(NominationResponse::voteCount).reversed().thenComparing(NominationResponse::createdAt)).toList();
    }

    @Transactional
    public NominationResponse nominate(Long clubId, Long userId, Long tmdbId) {
        ensureMember(clubId,userId); requireBallotOpen(clubId);
        return nominationRepository.findByClubIdAndTmdbIdAndArchivedAtIsNull(clubId,tmdbId).map(item->toResponse(item,userId)).orElseGet(()->{
            MovieCard movie=tmdbService.getMovie(tmdbId);
            ClubMovieNomination saved=nominationRepository.save(new ClubMovieNomination(clubId,movie.tmdbId(),userId,movie.title(),movie.posterUrl(),movie.releaseDate(),movie.tmdbRating()));
            return toResponse(saved,userId);
        });
    }

    @Transactional
    public NominationResponse vote(Long clubId, Long nominationId, Long userId) {
        ensureMember(clubId,userId); requireBallotOpen(clubId); ClubMovieNomination nomination=findActiveNomination(clubId,nominationId);
        if(!voteRepository.existsByNominationIdAndUserId(nominationId,userId)) voteRepository.save(new ClubMovieVote(nominationId,userId));
        return toResponse(nomination,userId);
    }

    @Transactional
    public NominationResponse removeVote(Long clubId, Long nominationId, Long userId) {
        ensureMember(clubId,userId); requireBallotOpen(clubId); ClubMovieNomination nomination=findActiveNomination(clubId,nominationId);
        voteRepository.deleteByNominationIdAndUserId(nominationId,userId); return toResponse(nomination,userId);
    }

    @Transactional
    public WatchNightResponse currentWatchNight(Long clubId, Long currentUserId) {
        Club club=findClub(clubId);
        requireCanView(clubId,currentUserId);
        ClubWatchNight active=watchNightRepository.findFirstByClubIdAndStatusInOrderByCreatedAtDesc(clubId,ACTIVE_STATUSES).orElse(null);
        if(active==null)return null;
        active=refreshLifecycle(club,active,Instant.now());
        return active==null?null:toWatchNightResponse(active);
    }

    @Transactional
    public WatchNightResponse scheduleWatchNight(Long clubId, Long userId, ScheduleWatchNightRequest request) {
        Club club=findClub(clubId); ensureOwner(club,userId);
        if(request.nominationId()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A nominated movie must be selected");
        if(request.scheduledFor()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Watch Night date and time are required");
        if(!request.scheduledFor().isAfter(Instant.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Watch Night must be scheduled in the future");
        ClubMovieNomination nomination=findActiveNomination(clubId,request.nominationId());

        ClubWatchNight existing=watchNightRepository.findFirstByClubIdAndStatusInOrderByCreatedAtDesc(clubId,ACTIVE_STATUSES).orElse(null);
        if(existing!=null){
            existing=refreshLifecycle(club,existing,Instant.now());
            if(existing!=null&&"LIVE".equals(existing.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"End the live Watch Night before scheduling another one.");
            if(existing!=null){existing.cancel();watchNightRepository.saveAndFlush(existing);watchRooms.closeWatchNight(existing.getId(),"This scheduled Watch Night was replaced by a new event.");}
        }

        ClubWatchNight saved=watchNightRepository.save(new ClubWatchNight(clubId,nomination.getId(),request.scheduledFor(),userId));
        String href="/clubs/"+club.getSlug();
        notifications.notifyClub(clubId,userId,"WATCH_NIGHT_SCHEDULED","Watch Night scheduled in "+club.getName(),nomination.getTitle()+" · "+request.scheduledFor(),href);
        return toWatchNightResponse(saved);
    }

    @Transactional
    public void cancelWatchNight(Long clubId, Long userId) {
        Club club=findClub(clubId); ensureOwner(club,userId);
        ClubWatchNight watchNight=watchNightRepository.findFirstByClubIdAndStatusInOrderByCreatedAtDesc(clubId,ACTIVE_STATUSES)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No active Watch Night found"));
        watchNight=refreshLifecycle(club,watchNight,Instant.now());
        if(watchNight==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No active Watch Night found");
        if("LIVE".equals(watchNight.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"A live Watch Night should be ended, not cancelled.");
        watchNight.cancel(); watchNightRepository.save(watchNight);
        watchRooms.closeWatchNight(watchNight.getId(),"This Watch Night was cancelled by the host.");
        notifications.notifyClub(clubId,userId,"WATCH_NIGHT_CANCELLED","Watch Night cancelled in "+club.getName(),
                "The upcoming Watch Night was cancelled by the host.","/clubs/"+club.getSlug());
    }

    @Transactional
    public WatchNightHistoryResponse completeWatchNight(Long clubId, Long userId) {
        Club club=findClub(clubId); ensureOwner(club,userId);
        ClubWatchNight watchNight=watchNightRepository.findFirstByClubIdAndStatusInOrderByCreatedAtDesc(clubId,ACTIVE_STATUSES)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No active Watch Night found"));
        Instant now=Instant.now();
        if(watchNight.getScheduledFor().isAfter(now)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You can end a Watch Night after its scheduled start time");
        if("SCHEDULED".equals(watchNight.getStatus())) { watchNight.markLive(); archiveCurrentBallot(clubId); }
        return completeInternal(club,watchNight,userId,true);
    }

    public List<WatchNightHistoryResponse> history(Long clubId, Long currentUserId) {
        requireCanView(clubId,currentUserId);
        return watchNightRepository.findByClubIdAndStatusOrderByScheduledForDesc(clubId,"COMPLETED").stream().map(w->toHistoryResponse(w,currentUserId)).toList();
    }

    @Transactional
    public WatchNightHistoryResponse rate(Long clubId, Long watchNightId, Long userId, RateWatchNightRequest request) {
        ensureMember(clubId,userId);
        ClubWatchNight watchNight=watchNightRepository.findById(watchNightId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Watch Night not found"));
        if(!watchNight.getClubId().equals(clubId)||!"COMPLETED".equals(watchNight.getStatus())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Completed Watch Night not found");
        if(request.rating()==null||request.rating()<1||request.rating()>5) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Rating must be between 1 and 5");
        String reaction=StringUtils.hasText(request.reaction())?request.reaction().trim().toUpperCase():null;
        if(reaction!=null&&!REACTIONS.contains(reaction)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown reaction");
        ClubWatchNightRating rating=ratingRepository.findByWatchNightIdAndUserId(watchNightId,userId).orElseGet(()->new ClubWatchNightRating(watchNightId,userId,request.rating(),reaction));
        rating.update(request.rating(),reaction); ratingRepository.save(rating);
        return toHistoryResponse(watchNight,userId);
    }

    @Transactional
    public void refreshAllWatchNightLifecycles(){
        Instant now=Instant.now();
        for(ClubWatchNight event:watchNightRepository.findByStatusIn(ACTIVE_STATUSES)){
            clubRepository.findById(event.getClubId()).ifPresent(club->refreshLifecycle(club,event,now));
        }
    }

    private ClubWatchNight refreshLifecycle(Club club, ClubWatchNight event, Instant now){
        Instant autoEndAt=event.getScheduledFor().plus(liveWindow);
        if("SCHEDULED".equals(event.getStatus())){
            if(!now.isBefore(autoEndAt)){
                archiveCurrentBallot(event.getClubId());
                completeInternal(club,event,null,false);
                return null;
            }
            if(!now.isBefore(event.getScheduledFor())){
                event.markLive(); watchNightRepository.save(event); archiveCurrentBallot(event.getClubId());
                ClubMovieNomination nomination=findAnyNomination(event.getClubId(),event.getNominationId());
                notifications.notifyClub(event.getClubId(),null,"WATCH_NIGHT_LIVE","Watch Night is live in "+club.getName(),
                        nomination.getTitle()+" is starting now. Join the Watch Room.","/clubs/"+club.getSlug()+"/watch-room");
            }
        }
        if("LIVE".equals(event.getStatus())&&!now.isBefore(autoEndAt)){
            completeInternal(club,event,null,false);
            return null;
        }
        return event;
    }

    private WatchNightHistoryResponse completeInternal(Club club,ClubWatchNight watchNight,Long actorUserId,boolean inviteRating){
        if(!"COMPLETED".equals(watchNight.getStatus())){watchNight.complete();watchNightRepository.save(watchNight);}
        ClubMovieNomination nomination=findAnyNomination(club.getId(),watchNight.getNominationId());
        watchRooms.closeWatchNight(watchNight.getId(),"This Watch Night has ended. Thanks for watching together!");
        String title=inviteRating?"How was "+nomination.getTitle()+"?":"Watch Night ended in "+club.getName();
        String body=inviteRating?"Rate the movie and leave a quick reaction for your club.":nomination.getTitle()+" has moved to Watch Night history.";
        notifications.notifyClub(club.getId(),actorUserId,"WATCH_NIGHT_COMPLETED",title,body,"/clubs/"+club.getSlug()+"#watch-history");
        return toHistoryResponse(watchNight,actorUserId);
    }

    private void archiveCurrentBallot(Long clubId) {
        nominationRepository.findByClubIdAndArchivedAtIsNullOrderByCreatedAtDesc(clubId).forEach(item -> {
            item.archive();
            nominationRepository.save(item);
        });
    }

    private void requireCanView(Long clubId, Long userId) {
        Club club=findClub(clubId);
        if (Club.VISIBILITY_PUBLIC.equals(club.getVisibility())) return;
        if (userId != null && memberRepository.existsByClubIdAndUserId(clubId,userId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This club is private and invite-only");
    }

    private ClubMovieNomination findAnyNomination(Long clubId, Long nominationId) {
        ClubMovieNomination nomination = nominationRepository.findById(nominationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nomination not found"));
        if (!nomination.getClubId().equals(clubId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nomination not found");
        return nomination;
    }

    private ClubMovieNomination findActiveNomination(Long clubId, Long nominationId) {
        ClubMovieNomination nomination = findAnyNomination(clubId, nominationId);
        if (nomination.getArchivedAt() != null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This nomination belongs to a completed Watch Night ballot");
        return nomination;
    }

    private Club findClub(Long clubId){return clubRepository.findById(clubId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Club not found"));}
    private void requireBallotOpen(Long clubId){if(watchNightRepository.findFirstByClubIdAndStatusOrderByCreatedAtDesc(clubId,"SCHEDULED").isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Voting is closed because a Watch Night has already been scheduled.");}
    private void ensureOwner(Club club,Long userId){if(!club.getCreatedBy().equals(userId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the club owner can manage Watch Night");}
    private void ensureClubExists(Long clubId){if(!clubRepository.existsById(clubId))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Club not found");}
    private void ensureMember(Long clubId,Long userId){ensureClubExists(clubId);if(!memberRepository.existsByClubIdAndUserId(clubId,userId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Join this club before participating");}

    private NominationResponse toResponse(ClubMovieNomination n,Long currentUserId){User user=userRepository.findById(n.getNominatedBy()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));boolean voted=currentUserId!=null&&voteRepository.existsByNominationIdAndUserId(n.getId(),currentUserId);return new NominationResponse(n.getId(),n.getClubId(),n.getTmdbId(),n.getTitle(),n.getPosterUrl(),n.getReleaseDate(),n.getTmdbRating(),n.getNominatedBy(),user.getUsername(),voteRepository.countByNominationId(n.getId()),voted,n.getCreatedAt());}

    private WatchNightResponse toWatchNightResponse(ClubWatchNight w){ClubMovieNomination n=findAnyNomination(w.getClubId(),w.getNominationId());User creator=userRepository.findById(w.getCreatedBy()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));return new WatchNightResponse(w.getId(),w.getClubId(),w.getNominationId(),n.getTmdbId(),n.getTitle(),n.getPosterUrl(),n.getReleaseDate(),n.getTmdbRating(),w.getScheduledFor(),w.getCreatedBy(),creator.getUsername(),w.getStatus(),w.getCreatedAt());}

    private WatchNightHistoryResponse toHistoryResponse(ClubWatchNight w,Long currentUserId){
        ClubMovieNomination n=findAnyNomination(w.getClubId(),w.getNominationId()); List<ClubWatchNightRating> ratings=ratingRepository.findByWatchNightId(w.getId());
        double avg=ratings.stream().mapToInt(ClubWatchNightRating::getRating).average().orElse(0.0);
        ClubWatchNightRating mine=currentUserId==null?null:ratings.stream().filter(r->r.getUserId().equals(currentUserId)).findFirst().orElse(null);
        return new WatchNightHistoryResponse(w.getId(),w.getClubId(),w.getNominationId(),n.getTmdbId(),n.getTitle(),n.getPosterUrl(),n.getReleaseDate(),n.getTmdbRating(),w.getScheduledFor(),w.getCompletedAt(),Math.round(avg*10.0)/10.0,ratings.size(),mine==null?null:mine.getRating(),mine==null?null:mine.getReaction());
    }
}
