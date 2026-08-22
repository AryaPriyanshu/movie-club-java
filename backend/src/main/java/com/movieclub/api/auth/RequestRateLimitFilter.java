package com.movieclub.api.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class RequestRateLimitFilter extends OncePerRequestFilter {
    private final RateLimitService rateLimits;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public RequestRateLimitFilter(RateLimitService rateLimits, ObjectMapper objectMapper,
                                  @Value("${movieclub.rate-limit.enabled:true}") boolean enabled) {
        this.rateLimits = rateLimits;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = rule(request);
        if (!enabled || rule == null) {
            chain.doFilter(request, response);
            return;
        }

        String client = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        RateLimitService.Decision decision = rateLimits.acquire(rule.name + ":" + client, rule.limit, rule.window, Instant.now());
        if (decision.allowed()) {
            chain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfterSeconds()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), Map.of(
                "timestamp", Instant.now().toString(),
                "status", HttpStatus.TOO_MANY_REQUESTS.value(),
                "error", HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                "message", "Too many attempts. Please wait before trying again.",
                "path", request.getRequestURI()
        ));
    }

    private Rule rule(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) return null;
        String path = request.getRequestURI();
        if ("/api/v1/auth/login".equals(path)) return new Rule("login", 10, Duration.ofMinutes(15));
        if ("/api/v1/auth/register".equals(path)) return new Rule("register", 5, Duration.ofHours(1));
        if ("/api/v1/auth/resend-verification".equals(path)) return new Rule("resend", 5, Duration.ofMinutes(15));
        if (path.matches("/api/v1/invites/[^/]+/accept")) return new Rule("invite", 30, Duration.ofHours(1));
        return null;
    }

    private record Rule(String name, int limit, Duration window) {}
}
