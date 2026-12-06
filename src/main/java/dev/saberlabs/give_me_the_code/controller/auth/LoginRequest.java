package dev.saberlabs.give_me_the_code.controller.auth;

import jakarta.validation.constraints.NotBlank;

/** Credentials for {@code POST /api/auth/login}. */
public record LoginRequest(@NotBlank(message = "Username is required") String username,
                            @NotBlank(message = "Password is required") String password) {
}
