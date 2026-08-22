package com.movieclub.api.turn;

import java.util.List;

public record IceServerResponse(List<String> urls, String username, String credential) {
    public static IceServerResponse publicServer(List<String> urls) {
        return new IceServerResponse(urls, null, null);
    }
}
