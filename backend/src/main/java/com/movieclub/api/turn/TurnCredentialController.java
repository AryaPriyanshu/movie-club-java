package com.movieclub.api.turn;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/watch-room")
public class TurnCredentialController {
    private final TurnCredentialService service;

    public TurnCredentialController(TurnCredentialService service) {
        this.service = service;
    }

    @GetMapping("/ice-config")
    public IceConfigResponse configuration(@AuthenticationPrincipal Jwt jwt) {
        return service.configuration(Long.valueOf(jwt.getSubject()));
    }
}
