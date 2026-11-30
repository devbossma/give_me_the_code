package dev.saberlabs.give_me_the_code.controller.history;

import jakarta.validation.constraints.NotNull;

public record RecordAttemptRequest(@NotNull(message = "challengeId is required") Long challengeId, boolean success) {
}
