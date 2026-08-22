package com.movieclub;

import java.util.ArrayList;
import java.util.List;

public class Movie {
    private final int id;
    private final String title;
    private final String genre;
    private final int year;
    private final List<Integer> ratings = new ArrayList<>();
    private final List<String> reviews = new ArrayList<>();

    public Movie(int id, String title, String genre, int year) {
        this.id = id;
        this.title = title;
        this.genre = genre;
        this.year = year;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getGenre() {
        return genre;
    }

    public int getYear() {
        return year;
    }

    public void addRating(int rating) {
        if (rating >= 1 && rating <= 5) {
            ratings.add(rating);
        }
    }

    public void addReview(String review) {
        if (review != null && !review.isBlank()) {
            reviews.add(review);
        }
    }

    public double getAverageRating() {
        if (ratings.isEmpty()) {
            return 0.0;
        }

        return ratings.stream()
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);
    }

    public List<String> getReviews() {
        return reviews;
    }

    @Override
    public String toString() {
        return String.format(
                "%d. %s (%d) | Genre: %s | Rating: %.1f/5",
                id,
                title,
                year,
                genre,
                getAverageRating()
        );
    }
}
