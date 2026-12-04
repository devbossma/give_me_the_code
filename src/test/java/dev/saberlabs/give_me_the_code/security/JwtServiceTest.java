package dev.saberlabs.give_me_the_code.security;

import dev.saberlabs.give_me_the_code.config.SecurityJwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
            Base64.getEncoder().encodeToString("unit-test-jwt-secret-key-at-least-32-bytes!!".getBytes());

    private final JwtService jwtService = new JwtService(new SecurityJwtProperties(SECRET, 60));

    @Test
    void aGeneratedTokenCarriesTheUsernameAsItsSubjectAndValidates() {
        String token = jwtService.generateToken("alice");

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isValid(token, "alice")).isTrue();
    }

    @Test
    void aTokenDoesNotValidateForTheWrongUsername() {
        String token = jwtService.generateToken("alice");

        assertThat(jwtService.isValid(token, "bob")).isFalse();
    }

    @Test
    void anExpiredTokenDoesNotValidate() {
        JwtService shortLived = new JwtService(new SecurityJwtProperties(SECRET, 0));
        String token = shortLived.generateToken("alice");

        assertThat(shortLived.isValid(token, "alice")).isFalse();
    }

    @Test
    void aTokenSignedWithADifferentKeyIsRejected() {
        String foreignSecret = Base64.getEncoder().encodeToString("a-completely-different-secret-key-32b".getBytes());
        String foreignToken = Jwts.builder().subject("alice")
                .signWith(Keys.hmacShaKeyFor(Base64.getDecoder().decode(foreignSecret)))
                .compact();

        assertThat(jwtService.extractUsername(foreignToken)).isNull();
        assertThat(jwtService.isValid(foreignToken, "alice")).isFalse();
    }

    @Test
    void garbageInputIsRejectedRatherThanThrowing() {
        assertThat(jwtService.extractUsername("not-a-real-token")).isNull();
        assertThat(jwtService.isValid("not-a-real-token", "alice")).isFalse();
    }
}
