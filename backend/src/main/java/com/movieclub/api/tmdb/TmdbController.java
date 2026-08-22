package com.movieclub.api.tmdb;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class TmdbController {
    private final TmdbService tmdbService;

    public TmdbController(TmdbService tmdbService) {
        this.tmdbService = tmdbService;
    }

    @GetMapping("/suggest")
public ResponseEntity<List<MovieCard>> suggest(
        @RequestParam String query
) {
    return ResponseEntity.ok(
            tmdbService.suggest(query)
    );
}

@GetMapping("/search")
    public ResponseEntity<MoviePage> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int page
    ) {
        return ResponseEntity.ok(tmdbService.search(query, page));
    }

    @GetMapping("/popular")
    public ResponseEntity<MoviePage> popular(@RequestParam(defaultValue = "1") int page) {
        return ResponseEntity.ok(tmdbService.popular(page));
    }

    @GetMapping("/top-rated")
    public ResponseEntity<MoviePage> topRated(@RequestParam(defaultValue = "1") int page) {
        return ResponseEntity.ok(tmdbService.topRated(page));
    }

    @GetMapping("/movies/{tmdbId}")
    public ResponseEntity<MovieCard> movie(@PathVariable long tmdbId) {
        return ResponseEntity.ok(tmdbService.getMovie(tmdbId));
    }
}
