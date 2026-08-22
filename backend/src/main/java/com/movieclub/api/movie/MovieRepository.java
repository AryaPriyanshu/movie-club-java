package com.movieclub.api.movie;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    List<Movie> findByTitleContainingIgnoreCaseOrGenreContainingIgnoreCase(String title, String genre);

    default List<Movie> search(String query) {
        return findByTitleContainingIgnoreCaseOrGenreContainingIgnoreCase(query, query);
    }
}
