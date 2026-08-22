package com.movieclub.api.ai;

import com.movieclub.api.club.Club;
import com.movieclub.api.club.ClubMemberRepository;
import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.club.watchnight.*;
import com.movieclub.api.tmdb.MovieCard;
import com.movieclub.api.tmdb.TmdbService;
import com.movieclub.api.watchlist.WatchlistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    private final GeminiService geminiService;
    private final TmdbService tmdbService;
    private final ClubRepository clubs;
    private final ClubMemberRepository members;
    private final ClubMovieNominationRepository nominations;
    private final WatchlistRepository watchlist;
    private final ClubWatchNightRepository watchNights;
    private final ClubWatchNightRatingRepository ratings;

    public AiController(GeminiService geminiService, TmdbService tmdbService, ClubRepository clubs,
                        ClubMemberRepository members, ClubMovieNominationRepository nominations,
                        WatchlistRepository watchlist, ClubWatchNightRepository watchNights, ClubWatchNightRatingRepository ratings) {
        this.geminiService=geminiService; this.tmdbService=tmdbService; this.clubs=clubs; this.members=members; this.nominations=nominations;
        this.watchlist=watchlist; this.watchNights=watchNights; this.ratings=ratings;
    }

    @GetMapping("/status") public Map<String,Object> status(){return Map.of("enabled",geminiService.enabled(),"model",geminiService.modelName());}

    @PostMapping("/recommendations")
    public AiRecommendationResponse recommendations(@RequestBody Map<String,String> request,@AuthenticationPrincipal Jwt jwt){
        String prompt=request.getOrDefault("prompt","").trim();
        if(!StringUtils.hasText(prompt))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tell AI what you feel like watching");
        if(!geminiService.enabled())return new AiRecommendationResponse(false,"Add GEMINI_API_KEY to the backend to enable AI recommendations.",List.of());
        Long userId=jwt==null?null:Long.valueOf(jwt.getSubject());
        return resolve(enrichForUser(prompt,userId));
    }

    @GetMapping("/clubs/{clubId}/watch-night-suggestions")
    public AiRecommendationResponse clubWatchSuggestions(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){
        Long userId=Long.valueOf(jwt.getSubject());
        if(!members.existsByClubIdAndUserId(clubId,userId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Join this club to get personalized Watch Night suggestions");
        Club club=clubs.findById(clubId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Club not found"));
        List<String> existing=nominations.findByClubIdAndArchivedAtIsNullOrderByCreatedAtDesc(clubId).stream().map(ClubMovieNomination::getTitle).toList();
        if(!geminiService.enabled())return new AiRecommendationResponse(false,"Add GEMINI_API_KEY to enable AI club suggestions.",List.of());
        List<String> watched=watchNights.findByClubIdAndStatusOrderByScheduledForDesc(clubId,"COMPLETED").stream().limit(12)
                .map(w->{String title=nominations.findById(w.getNominationId()).map(ClubMovieNomination::getTitle).orElse("");double avg=ratings.findByWatchNightId(w.getId()).stream().mapToInt(ClubWatchNightRating::getRating).average().orElse(0);return StringUtils.hasText(title)?title+(avg>0?" (club "+String.format(java.util.Locale.ROOT,"%.1f",avg)+"/5)":""):"";})
                .filter(StringUtils::hasText).toList();
        String prompt="Recommend social Watch Night movies for a club named '"+club.getName()+"'. Club description: "+club.getDescription()+
                ". Avoid movies already nominated: "+String.join(", ",existing)+
                ". Movies this club already watched: "+String.join(", ",watched)+
                ". Prefer a varied set that fits the club and works well for a group. "+userTaste(userId);
        AiRecommendationResponse result=resolve(prompt);
        Set<String> used=existing.stream().map(String::toLowerCase).collect(Collectors.toSet());
        return new AiRecommendationResponse(result.aiEnabled(),result.explanation(),result.movies().stream().filter(m->!used.contains(m.title().toLowerCase())).limit(6).toList());
    }

    private String enrichForUser(String prompt,Long userId){return userId==null?prompt:prompt+"\n\nPersonalize when useful. "+userTaste(userId);}

    private String userTaste(Long userId){
        List<String> saved=watchlist.findByUserIdOrderByAddedAtDesc(userId).stream().limit(12).map(i->i.getTitle()).toList();
        List<String> reactions=ratings.findByUserIdOrderByUpdatedAtDesc(userId).stream().limit(10).map(r->{
            String title=watchNights.findById(r.getWatchNightId()).flatMap(w->nominations.findById(w.getNominationId())).map(ClubMovieNomination::getTitle).orElse("Movie");
            return title+" ("+r.getRating()+"/5"+(r.getReaction()==null?"":", "+r.getReaction())+")";
        }).toList();
        StringBuilder b=new StringBuilder("User taste context:");
        if(!saved.isEmpty())b.append(" saved/watchlist movies: ").append(String.join(", ",saved)).append(".");
        if(!reactions.isEmpty())b.append(" past Watch Night ratings: ").append(String.join("; ",reactions)).append(".");
        if(saved.isEmpty()&&reactions.isEmpty())b.append(" no history yet; prioritize the explicit request.");
        return b.toString();
    }

    private AiRecommendationResponse resolve(String prompt){
        List<String> queries=geminiService.recommendationQueries(prompt); LinkedHashMap<Long,MovieCard> unique=new LinkedHashMap<>();
        for(String query:queries){try{tmdbService.search(query,1).movies().stream().filter(movie->movie.title().equalsIgnoreCase(query)||unique.size()<6).findFirst().ifPresent(movie->unique.putIfAbsent(movie.tmdbId(),movie));}catch(RuntimeException ignored){}if(unique.size()>=6)break;}
        List<MovieCard> movies=unique.values().stream().limit(6).toList();
        String explanation=geminiService.explainRecommendations(prompt,movies.stream().map(MovieCard::title).toList());
        return new AiRecommendationResponse(true,explanation,movies);
    }
}
