package com.movieclub.api.tmdb;

public class TmdbUnavailableException extends RuntimeException {
    public TmdbUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public TmdbUnavailableException(String message) {
        super(message);
    }
}
