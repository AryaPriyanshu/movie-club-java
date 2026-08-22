package com.movieclub.api.auth;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SessionCookieService sessionCookies,
                                            RequestRateLimitFilter rateLimitFilter,
                                            OriginValidationFilter originValidationFilter) throws Exception {
        BearerTokenResolver cookieTokenResolver = new CookieBearerTokenResolver(sessionCookies.cookieName());
        return http
                .csrf(csrf -> csrf.disable())
                .httpBasic(httpBasic -> httpBasic.disable())
                .formLogin(formLogin -> formLogin.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(rateLimitFilter, BearerTokenAuthenticationFilter.class)
                .addFilterBefore(originValidationFilter, RequestRateLimitFilter.class)
                .authorizeHttpRequests(auth -> auth

                        // Allow Spring Boot to render/return application errors.
                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR,
                                DispatcherType.FORWARD
                        ).permitAll()

                        // Public authentication endpoints.
                        .requestMatchers(
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/availability/**",
                                "/api/v1/auth/verify-email",
                                "/api/v1/auth/resend-verification"
                        ).permitAll()

                        // Public movie catalog.
                        .requestMatchers(
                                "/api/v1/catalog/**",
                                "/api/v1/movies/**"
                        ).permitAll()

                        // Public user-uploaded profile images.
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()

                        // Public AI availability check.
                        .requestMatchers(
                                "/api/v1/ai/status"
                        ).permitAll()

                        // Invite previews are public; accepting an invite still requires authentication.
                        .requestMatchers(HttpMethod.GET, "/api/v1/invites/*").permitAll()


                        // Public actuator endpoints used by this project.
                        .requestMatchers(
                                "/actuator/**"
                        ).permitAll()

                        // WebSocket handshake authenticates its token in a dedicated interceptor.
                        .requestMatchers("/ws/**").permitAll()

                        // Watch Room history/moderation is private even though normal club pages are public.
                        .requestMatchers("/api/v1/clubs/*/watch-room/**").authenticated()

                        // Anyone may read clubs and their public content.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/clubs",
                                "/api/v1/clubs/**"
                        ).permitAll()

                        // Everything else requires a valid JWT.
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2.bearerTokenResolver(cookieTokenResolver).jwt(Customizer.withDefaults())
                )
                .build();
    }
}
