package com.movieclub.api.watchlist;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/watchlist")
public class WatchlistController {

    private final WatchlistService service;

    public WatchlistController(WatchlistService service) {
        this.service = service;
    }

    @GetMapping
    public List<WatchlistResponse> get(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return service.getWatchlist(Long.valueOf(jwt.getSubject()));
    }

    @PostMapping("/{tmdbId}")
    @ResponseStatus(HttpStatus.CREATED)
    public WatchlistResponse add(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long tmdbId
    ) {
        return service.add(Long.valueOf(jwt.getSubject()), tmdbId);
    }

    @DeleteMapping("/{tmdbId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long tmdbId
    ) {
        service.remove(Long.valueOf(jwt.getSubject()), tmdbId);
    }
}
