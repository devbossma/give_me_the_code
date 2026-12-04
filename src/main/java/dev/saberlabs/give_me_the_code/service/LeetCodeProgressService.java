package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeDifficultyCount;
import dev.saberlabs.give_me_the_code.client.RecentAcSubmission;
import dev.saberlabs.give_me_the_code.controller.leetcode.LeetCodeProgressDto;
import dev.saberlabs.give_me_the_code.controller.leetcode.RecentSubmissionDto;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Public LeetCode profile data for any username, not just the caller's own linked one: LeetCode
 * itself requires no auth for this, so our only access control is that the caller must be
 * authenticated against this API. {@code UserController}'s "my progress" convenience just calls
 * this with the caller's own linked username.
 */
@Service
public class LeetCodeProgressService {

    /**
     * LeetCode's own API takes only a limit, no offset and no total count, so there is nothing
     * to page against; this just stops a caller from asking for an unbounded amount of data.
     */
    private static final int MAX_RECENT_SUBMISSIONS = 100;

    private final LeetCodeClient leetCodeClient;

    public LeetCodeProgressService(LeetCodeClient leetCodeClient) {
        this.leetCodeClient = leetCodeClient;
    }

    /**
     * Cached: this is a live call to the real, rate-limited LeetCode API on every cache miss, and
     * a user's solved-count breakdown has no reason to be re-fetched on every single request.
     */
    @Cacheable(cacheNames = "leetCodeProgress", key = "#leetcodeUsername")
    public LeetCodeProgressDto progressFor(String leetcodeUsername) {
        List<LeetCodeDifficultyCount> counts = leetCodeClient.fetchSolvedCounts(leetcodeUsername);
        if (counts.isEmpty()) {
            throw new ResourceNotFoundException("No such LeetCode user: " + leetcodeUsername);
        }
        return new LeetCodeProgressDto(leetcodeUsername,
                countFor(counts, "Easy"), countFor(counts, "Medium"), countFor(counts, "Hard"),
                countFor(counts, "All"));
    }

    @Cacheable(cacheNames = "leetCodeRecentSubmissions", key = "#leetcodeUsername + ':' + #limit")
    public List<RecentSubmissionDto> recentSubmissionsFor(String leetcodeUsername, int limit) {
        int bounded = Math.clamp(limit, 1, MAX_RECENT_SUBMISSIONS);
        return leetCodeClient.fetchRecentAcSubmissions(leetcodeUsername, bounded).stream()
                .map(LeetCodeProgressService::toDto)
                .toList();
    }

    private static RecentSubmissionDto toDto(RecentAcSubmission raw) {
        Instant submittedAt = raw.timestamp() == null ? null : Instant.ofEpochSecond(Long.parseLong(raw.timestamp()));
        return new RecentSubmissionDto(raw.title(), raw.titleSlug(), submittedAt);
    }

    private static int countFor(List<LeetCodeDifficultyCount> counts, String difficulty) {
        return counts.stream()
                .filter(c -> difficulty.equalsIgnoreCase(c.difficulty()))
                .mapToInt(LeetCodeDifficultyCount::count)
                .findFirst()
                .orElse(0);
    }
}
