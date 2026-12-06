package dev.saberlabs.give_me_the_code.controller.leetcode;

import java.time.Instant;

/** One of a LeetCode account's recent accepted submissions, returned by {@code GET .../recent-submissions}. */
public record RecentSubmissionDto(String title, String titleSlug, Instant submittedAt) {
}
