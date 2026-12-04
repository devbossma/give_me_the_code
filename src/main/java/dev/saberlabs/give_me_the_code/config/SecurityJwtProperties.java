package dev.saberlabs.give_me_the_code.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe binding for {@code security.jwt.*}, in place of field-by-field {@code @Value}
 * injection. {@code @Validated} makes a missing/blank secret fail fast at startup with a clear
 * message, instead of failing deep inside {@code JwtService}'s constructor when it tries to
 * base64-decode a blank string.
 */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record SecurityJwtProperties(
        @NotBlank(message = "security.jwt.secret must be set (base64, at least 32 bytes decoded)") String secret,
        @Positive(message = "security.jwt.expiration-minutes must be positive") long expirationMinutes) {
}
