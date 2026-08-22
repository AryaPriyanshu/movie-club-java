package com.movieclub.api.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
class OriginValidationFilterTest {
    private final OriginValidationFilter filter = new OriginValidationFilter(
            new ObjectMapper(), "http://localhost:3000,https://movies.example.test"
    );

    @Test
    void allowsStateChangesFromTheConfiguredOrigin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/clubs");
        request.addHeader("Origin", "https://movies.example.test");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertEquals(request, chain.getRequest());
    }

    @Test
    void rejectsCrossSiteStateChanges() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/clubs");
        request.addHeader("Origin", "https://attacker.example.test");
        request.addHeader("Sec-Fetch-Site", "cross-site");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(403, response.getStatus());
        assertEquals("Forbidden", new ObjectMapper().readTree(response.getContentAsString()).get("error").asText());
        assertEquals("/api/v1/clubs", new ObjectMapper().readTree(response.getContentAsString()).get("path").asText());
    }
}
