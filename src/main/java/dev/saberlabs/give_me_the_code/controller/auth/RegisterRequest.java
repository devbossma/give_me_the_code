package dev.saberlabs.give_me_the_code.controller.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code leetcodeUsername} is optional: see {@link dev.saberlabs.give_me_the_code.model.User}. */
public record RegisterRequest(
        @NotBlank(message = "Username is required") String username,
        @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters")
        String password,
        @NotBlank(message = "Email is required") @Email(message = "Email must be a valid address") String email,
        String leetcodeUsername) {
}
