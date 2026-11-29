package com.gridpulse.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "unit-test-secret-key-that-is-long-enough-32b!";

    private JwtAuthenticationFilter filter;
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(new JwtUtil(SECRET));
        chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenReturn(Mono.empty());
    }

    private String token(String role, long ttlMs, String secret) {
        return Jwts.builder().subject("john").claim("role", role).claim("uid", 2)
                .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> builder, String token) {
        if (token != null) builder.header("Authorization", "Bearer " + token);
        return MockServerWebExchange.from(builder.build());
    }

    @Test
    void publicLoginEndpointPassesWithoutToken() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.post("/auth/login"), null);
        filter.filter(ex, chain).block();
        verify(chain).filter(any());
    }

    @Test
    void missingTokenIsRejectedWith401() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/usage/meter/1"), null);
        filter.filter(ex, chain).block();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(chain, never()).filter(any());
    }

    @Test
    void tamperedTokenIsRejectedWith401() {
        String bad = token("ADMIN", 60_000, "another-secret-key-another-secret-key-123456");
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/meters"), bad);
        filter.filter(ex, chain).block();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void expiredTokenIsRejectedWith401() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/meters"), token("USER", -1000, SECRET));
        filter.filter(ex, chain).block();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void userCannotCreateMeters() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.post("/api/meters"), token("USER", 60_000, SECRET));
        filter.filter(ex, chain).block();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(chain, never()).filter(any());
    }

    @Test
    void adminCanCreateMeters() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.post("/api/meters"), token("ADMIN", 60_000, SECRET));
        filter.filter(ex, chain).block();
        verify(chain).filter(any());
    }

    @Test
    void userCanReadMetersAndPostUsage() {
        filter.filter(exchange(MockServerHttpRequest.get("/api/meters"), token("USER", 60_000, SECRET)), chain).block();
        filter.filter(exchange(MockServerHttpRequest.post("/api/usage"), token("USER", 60_000, SECRET)), chain).block();
        verify(chain, org.mockito.Mockito.times(2)).filter(any());
    }

    @Test
    void userCannotListUsers() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/auth/users"), token("USER", 60_000, SECRET));
        filter.filter(ex, chain).block();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
