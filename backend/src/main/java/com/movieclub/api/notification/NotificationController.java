package com.movieclub.api.notification;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service){this.service=service;}
    private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}
    @GetMapping public List<NotificationResponse> list(@AuthenticationPrincipal Jwt jwt){return service.list(uid(jwt));}
    @GetMapping("/unread-count") public Map<String,Long> unread(@AuthenticationPrincipal Jwt jwt){return Map.of("count",service.unread(uid(jwt)));}
    @PostMapping("/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) public void read(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){service.markRead(uid(jwt),id);}
    @PostMapping("/read-all") @ResponseStatus(HttpStatus.NO_CONTENT) public void readAll(@AuthenticationPrincipal Jwt jwt){service.markAllRead(uid(jwt));}
}
