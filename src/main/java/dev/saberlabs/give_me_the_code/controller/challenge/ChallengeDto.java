package dev.saberlabs.give_me_the_code.controller.challenge;

import dev.saberlabs.give_me_the_code.model.Difficulty;

import java.time.LocalDate;

/** The public shape of a {@link dev.saberlabs.give_me_the_code.model.Challenge}. */
public record ChallengeDto(Long id, String leetcodeQuestionId, String title, String titleSlug,
                            Difficulty difficulty, String link, String content, LocalDate challengeDate) {
}
