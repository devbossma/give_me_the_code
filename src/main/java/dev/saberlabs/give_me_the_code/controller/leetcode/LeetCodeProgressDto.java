package dev.saberlabs.give_me_the_code.controller.leetcode;

/**
 * A LeetCode account's solved-count breakdown by difficulty. Returned both by the public
 * per-username lookup and by the caller's own {@code GET /api/me/leetcode-progress} convenience.
 */
public record LeetCodeProgressDto(String leetcodeUsername, int easySolved, int mediumSolved, int hardSolved,
                                   int totalSolved) {
}
