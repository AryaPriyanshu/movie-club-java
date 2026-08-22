package com.movieclub.api.club.invite;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ClubInviteController {
    private final ClubInviteService service;
    public ClubInviteController(ClubInviteService service){this.service=service;}
    private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}

    @PostMapping("/clubs/{clubId}/invites")
    @ResponseStatus(HttpStatus.CREATED)
    public InviteResponse create(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt){return service.create(clubId,uid(jwt));}

    @DeleteMapping("/clubs/{clubId}/invites/{inviteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long clubId,@PathVariable Long inviteId,@AuthenticationPrincipal Jwt jwt){service.revoke(clubId,inviteId,uid(jwt));}

    @GetMapping("/invites/{token}")
    public InvitePreviewResponse preview(@PathVariable String token){return service.preview(token);}

    @PostMapping("/invites/{token}/accept")
    public InvitePreviewResponse accept(@PathVariable String token,@AuthenticationPrincipal Jwt jwt){return service.accept(token,uid(jwt));}
}
