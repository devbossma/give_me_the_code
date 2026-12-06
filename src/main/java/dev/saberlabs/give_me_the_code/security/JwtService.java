package dev.saberlabs.give_me_the_code.security;

import dev.saberlabs.give_me_the_code.config.SecurityJwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

/**
 * Issues and validates the HS256-signed JWTs this API uses for stateless authentication.
 * {@code security.jwt.secret} must be a base64-encoded value at least 32 bytes long once
 * decoded (HS256's minimum key size); there is no built-in default, the same way the sibling
 * coffee-shop project never defaults its barista password hash.
 */
@Component
public class JwtService {

    private final SecretKey key;
    private final long expirationMillis;

    public JwtService(SecurityJwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(properties.secret()));
        this.expirationMillis = Duration.ofMinutes(properties.expirationMinutes()).toMillis();
    }

    /** @return a signed JWT with {@code username} as its subject, expiring per {@code security.jwt.expiration-minutes} */
    public String generateToken(String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(key)
                .compact();
    }

    /** Null if the token is malformed, tampered with, or expired, rather than throwing. */
    public String extractUsername(String token) {
        try {
            return parseClaims(token).getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    /** @return true only if the token's signature checks out, its subject is exactly {@code username}, and it hasn't expired */
    public boolean isValid(String token, String username) {
        try {
            Claims claims = parseClaims(token);
            return claims.getSubject().equals(username) && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
