package com.movieclub.api.club;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/clubs")
public class MyClubsController {

    private final ClubService service;

    public MyClubsController(ClubService service) {
        this.service = service;
    }

    @GetMapping
    public List<ClubResponse> mine(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return service.mine(
                Long.valueOf(jwt.getSubject())
        );
    }
}
