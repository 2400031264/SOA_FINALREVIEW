package com.gridpulse.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {
    private static final String SECRET = "unit-test-secret-key-that-is-long-enough-32b!";

    @Test
    void parsesValidToken() {
        String t = Jwts.builder().subject("admin").claim("role", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();
        Claims c = new JwtUtil(SECRET).parse(t);
        assertThat(c.getSubject()).isEqualTo("admin");
        assertThat(c.get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> new JwtUtil(SECRET).parse("not.a.jwt")).isInstanceOf(JwtException.class);
    }
}
