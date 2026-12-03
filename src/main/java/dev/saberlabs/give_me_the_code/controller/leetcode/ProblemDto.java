package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.model.Difficulty;

public record ProblemDto(String leetcodeQuestionId, String title, String titleSlug, Difficulty difficulty,
                          boolean paidOnly) {
}
