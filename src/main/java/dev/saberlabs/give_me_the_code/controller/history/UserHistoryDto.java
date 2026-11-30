package dev.saberlabs.give_me_the_code.controller.history;

import dev.saberlabs.give_me_the_code.model.Difficulty;

import java.time.Instant;

public record UserHistoryDto(Long id, Long challengeId, String challengeTitle, Difficulty difficulty,
                              boolean success, Boolean verifiedAgainstLeetCode, Instant attemptedAt) {
}
