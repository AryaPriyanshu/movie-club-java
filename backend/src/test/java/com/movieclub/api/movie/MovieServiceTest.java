package com.movieclub.api.movie;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MovieServiceTest {
    @Test
    void returnsAllMoviesWhenQueryIsBlank() {
        MovieRepository repository = mock(MovieRepository.class);
        when(repository.findAll()).thenReturn(List.of(
                new Movie(1L, "Inception", "Science Fiction", 2010),
                new Movie(2L, "Parasite", "Thriller", 2019)));
        MovieService service = new MovieService(repository);
        assertEquals(2, service.getMovies(null).size());
    }

    @Test
    void throwsWhenMovieDoesNotExist() {
        MovieRepository repository = mock(MovieRepository.class);
        when(repository.findById(999L)).thenReturn(Optional.empty());
        MovieService service = new MovieService(repository);
        assertThrows(MovieNotFoundException.class, () -> service.getMovie(999L));
    }
}
