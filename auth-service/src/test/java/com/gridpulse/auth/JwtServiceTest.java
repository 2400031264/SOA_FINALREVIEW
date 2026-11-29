package com.gridpulse.auth;

import com.gridpulse.auth.model.Role;
import com.gridpulse.auth.model.User;
import com.gridpulse.auth.service.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-key-that-is-long-enough-32b!";

    private User user() {
        User u = new User("admin", "a@b.com", "x", Role.ADMIN);
        u.setId(7L);
        return u;
    }

    @Test
    void generatedTokenCarriesUsernameAndRole() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generateToken(user());
        Claims c = jwt.parse(token);
        assertThat(c.getSubject()).isEqualTo("admin");
        assertThat(c.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(jwt.isValid(token)).isTrue();
    }

    @Test
    void expiredTokenIsInvalid() {
        JwtService jwt = new JwtService(SECRET, -1000);
        assertThat(jwt.isValid(jwt.generateToken(user()))).isFalse();
    }

    @Test
    void tokenSignedWithDifferentKeyIsInvalid() {
        String token = new JwtService("a-completely-different-secret-key-0123456789!!", 60_000).generateToken(user());
        assertThat(new JwtService(SECRET, 60_000).isValid(token)).isFalse();
    }

    @Test
    void garbageIsInvalid() {
        assertThat(new JwtService(SECRET, 60_000).isValid("abc")).isFalse();
    }
}
