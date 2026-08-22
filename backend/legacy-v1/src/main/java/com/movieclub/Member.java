package com.movieclub;

import java.util.ArrayList;
import java.util.List;

public class Member {
    private final int id;
    private final String name;
    private final List<Movie> watchlist = new ArrayList<>();

    public Member(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void addToWatchlist(Movie movie) {
        if (movie != null && !watchlist.contains(movie)) {
            watchlist.add(movie);
        }
    }

    public List<Movie> getWatchlist() {
        return watchlist;
    }
}
