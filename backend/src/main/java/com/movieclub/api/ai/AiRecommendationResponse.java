package com.movieclub.api.ai;

import com.movieclub.api.tmdb.MovieCard;
import java.util.List;

public record AiRecommendationResponse(boolean aiEnabled, String explanation, List<MovieCard> movies) {}
