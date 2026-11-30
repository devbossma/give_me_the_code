package dev.saberlabs.give_me_the_code.controller.user;

import jakarta.validation.constraints.NotBlank;

public record LinkLeetCodeUsernameRequest(
        @NotBlank(message = "leetcodeUsername is required") String leetcodeUsername) {
}
