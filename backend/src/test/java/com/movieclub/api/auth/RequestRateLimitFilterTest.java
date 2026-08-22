package com.movieclub.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RequestRateLimitFilterTest {
    @Test
    void returnsACompleteJsonErrorAfterTheLoginLimit() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        RequestRateLimitFilter filter = new RequestRateLimitFilter(new RateLimitService(), objectMapper, true);

        for (int attempt = 1; attempt <= 10; attempt++) {
            MockHttpServletRequest allowed = loginRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(allowed, response, new MockFilterChain());
            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(loginRequest(), blocked, new MockFilterChain());

        assertEquals(429, blocked.getStatus());
        assertNotNull(blocked.getHeader("Retry-After"));
        JsonNode error = objectMapper.readTree(blocked.getContentAsString());
        assertEquals(429, error.get("status").asInt());
        assertEquals("Too Many Requests", error.get("error").asText());
        assertEquals("/api/v1/auth/login", error.get("path").asText());
    }

    private MockHttpServletRequest loginRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr("198.51.100.25");
        return request;
    }
}
