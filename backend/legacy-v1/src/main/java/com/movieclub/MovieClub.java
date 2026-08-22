package com.movieclub;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class MovieClub {
    private final List<Movie> movies = new ArrayList<>();
    private final List<Member> members = new ArrayList<>();

    public void addMovie(Movie movie) {
        movies.add(movie);
    }

    public void addMember(Member member) {
        members.add(member);
    }

    public List<Movie> getMovies() {
        return movies;
    }

    public Optional<Movie> findMovieById(int id) {
        return movies.stream()
                .filter(movie -> movie.getId() == id)
                .findFirst();
    }

    public Optional<Member> findMemberById(int id) {
        return members.stream()
                .filter(member -> member.getId() == id)
                .findFirst();
    }

    public List<Movie> searchMovies(String keyword) {
        String search = keyword.toLowerCase();

        return movies.stream()
                .filter(movie ->
                        movie.getTitle().toLowerCase().contains(search)
                                || movie.getGenre().toLowerCase().contains(search))
                .toList();
    }

    public List<Movie> topRatedMovies() {
        return movies.stream()
                .sorted(Comparator.comparingDouble(Movie::getAverageRating).reversed())
                .toList();
    }
}
