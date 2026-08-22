package com.movieclub.api.club.watchnight;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/clubs/{clubId}/watch-night")
public class ClubWatchNightController {
    private final ClubWatchNightService service;
    public ClubWatchNightController(ClubWatchNightService service){this.service=service;}
    private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}
    private Long optionalUid(Jwt jwt){return jwt==null?null:uid(jwt);}

    @GetMapping("/event")
    public ResponseEntity<WatchNightResponse> currentEvent(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){
        WatchNightResponse event=service.currentWatchNight(clubId,optionalUid(jwt));
        return event==null?ResponseEntity.noContent().build():ResponseEntity.ok(event);
    }
    @PostMapping("/event") @ResponseStatus(HttpStatus.CREATED)
    public WatchNightResponse scheduleEvent(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt,@RequestBody ScheduleWatchNightRequest request){return service.scheduleWatchNight(clubId,uid(jwt),request);}
    @DeleteMapping("/event") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelEvent(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){service.cancelWatchNight(clubId,uid(jwt));}
    @PostMapping("/event/complete")
    public WatchNightHistoryResponse completeEvent(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){return service.completeWatchNight(clubId,uid(jwt));}

    @GetMapping("/history")
    public List<WatchNightHistoryResponse> history(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){return service.history(clubId,optionalUid(jwt));}
    @PostMapping("/history/{watchNightId}/rating")
    public WatchNightHistoryResponse rate(@PathVariable Long clubId,@PathVariable Long watchNightId,@AuthenticationPrincipal Jwt jwt,@RequestBody RateWatchNightRequest request){return service.rate(clubId,watchNightId,uid(jwt),request);}

    @GetMapping("/nominations")
    public List<NominationResponse> nominations(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){return service.list(clubId,optionalUid(jwt));}
    @PostMapping("/nominations/{tmdbId}") @ResponseStatus(HttpStatus.CREATED)
    public NominationResponse nominate(@PathVariable Long clubId,@PathVariable Long tmdbId,@AuthenticationPrincipal Jwt jwt){return service.nominate(clubId,uid(jwt),tmdbId);}
    @PostMapping("/nominations/{nominationId}/vote")
    public NominationResponse vote(@PathVariable Long clubId,@PathVariable Long nominationId,@AuthenticationPrincipal Jwt jwt){return service.vote(clubId,nominationId,uid(jwt));}
    @DeleteMapping("/nominations/{nominationId}/vote")
    public NominationResponse removeVote(@PathVariable Long clubId,@PathVariable Long nominationId,@AuthenticationPrincipal Jwt jwt){return service.removeVote(clubId,nominationId,uid(jwt));}
}
