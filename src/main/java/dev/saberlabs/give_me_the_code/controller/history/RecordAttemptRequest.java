package dev.saberlabs.give_me_the_code.controller.history;

import jakarta.validation.constraints.NotNull;

/** Body for {@code POST /api/history}: which challenge, and whether the caller is reporting success. */
public record RecordAttemptRequest(@NotNull(message = "challengeId is required") Long challengeId, boolean success) {
}
