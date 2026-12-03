package dev.saberlabs.give_me_the_code.client;

/**
 * One entry of {@code recentAcSubmissionList(username, limit)}, a public-profile query.
 * {@code timestamp} is Unix epoch seconds as a string, LeetCode's own wire format for it.
 */
public record RecentAcSubmission(String title, String titleSlug, String timestamp) {
}
