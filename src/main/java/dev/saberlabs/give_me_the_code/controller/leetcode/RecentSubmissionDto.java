package dev.saberlabs.give_me_the_code.controller.leetcode;

import java.time.Instant;

public record RecentSubmissionDto(String title, String titleSlug, Instant submittedAt) {
}
