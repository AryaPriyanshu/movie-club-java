package com.movieclub.api.club.watchroom;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/clubs/{clubId}/watch-room/{watchNightId}")
public class WatchRoomController {
    private final WatchRoomService service;
    public WatchRoomController(WatchRoomService service){this.service=service;}
    private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}

    @GetMapping("/messages")
    public List<WatchRoomMessageResponse> messages(@PathVariable Long clubId,@PathVariable Long watchNightId,@AuthenticationPrincipal Jwt jwt){
        return service.history(clubId,watchNightId,uid(jwt));
    }

    @GetMapping("/bans")
    public List<Map<String,Object>> bans(@PathVariable Long clubId,@PathVariable Long watchNightId,@AuthenticationPrincipal Jwt jwt){
        return service.bannedMembers(clubId,watchNightId,uid(jwt));
    }

    @DeleteMapping("/bans/{userId}")
    public void unban(@PathVariable Long clubId,@PathVariable Long watchNightId,@PathVariable Long userId,@AuthenticationPrincipal Jwt jwt){
        service.unban(clubId,watchNightId,uid(jwt),userId);
    }
}
