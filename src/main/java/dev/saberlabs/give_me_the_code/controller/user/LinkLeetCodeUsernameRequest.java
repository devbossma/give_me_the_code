package dev.saberlabs.give_me_the_code.controller.user;

import jakarta.validation.constraints.NotBlank;

/**
 * Body for {@code PATCH /api/me/leetcode-username}. Never verified against LeetCode itself (see
 * {@link dev.saberlabs.give_me_the_code.service.UserService#linkLeetCodeUsername} for why) -
 * only checked for not being blank and not already claimed by another account.
 */
public record LinkLeetCodeUsernameRequest(
        @NotBlank(message = "leetcodeUsername is required") String leetcodeUsername) {
}
