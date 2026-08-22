package com.movieclub.api.club;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/clubs")
public class ClubController {
    private final ClubService service;
    public ClubController(ClubService service) { this.service = service; }
    private Long optionalUid(Jwt jwt) { return jwt == null ? null : Long.valueOf(jwt.getSubject()); }

    @GetMapping public List<ClubResponse> list() { return service.list(); }
    @GetMapping("/slug/{slug}") public ClubResponse getBySlug(@PathVariable String slug, @AuthenticationPrincipal Jwt jwt) { return service.getBySlug(slug, optionalUid(jwt)); }
    @GetMapping("/{id}") public ClubResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { return service.get(id, optionalUid(jwt)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ClubResponse create(@AuthenticationPrincipal Jwt jwt, @RequestBody CreateClubRequest request) {
        return service.create(Long.valueOf(jwt.getSubject()), request);
    }

    @PutMapping("/{id}")
    public ClubResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody UpdateClubRequest request) {
        return service.update(Long.valueOf(jwt.getSubject()), id, request);
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) { service.delete(Long.valueOf(jwt.getSubject()), id); }

    @PostMapping("/{id}/join")
    public ClubResponse join(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) { return service.join(Long.valueOf(jwt.getSubject()), id); }

    @DeleteMapping("/{id}/membership") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) { service.leave(Long.valueOf(jwt.getSubject()), id); }
}
