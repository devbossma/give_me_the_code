package dev.saberlabs.give_me_the_code.client;

/**
 * One entry of {@code matchedUser.submitStatsGlobal.acSubmissionNum}: {@code difficulty} is
 * {@code "All"}, {@code "Easy"}, {@code "Medium"}, or {@code "Hard"}, where {@code "All"} is the
 * user's total solved count across every difficulty.
 */
public record LeetCodeDifficultyCount(String difficulty, int count) {
}
