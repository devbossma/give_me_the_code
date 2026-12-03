package dev.saberlabs.give_me_the_code.client;

/** One entry of {@code questionList(...).data}, LeetCode's public problem catalog. */
public record LeetCodeProblemSummary(String frontendQuestionId, String title, String titleSlug,
                                      String difficulty, boolean paidOnly) {
}
