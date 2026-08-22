package com.movieclub.api.turn;

import java.util.List;

public record IceConfigResponse(List<IceServerResponse> iceServers, long expiresAt) {}
