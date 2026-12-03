package dev.saberlabs.give_me_the_code.client;

import java.util.List;

/**
 * The shape of {@code questionList(...)} exactly as LeetCode's GraphQL endpoint returns it:
 * unlike {@code recentAcSubmissionList}, this query reports a real {@code totalNum}, so callers
 * can build a genuine {@code Page} out of it instead of a bounded, un-paged list.
 */
public record LeetCodeProblemPage(int totalNum, List<LeetCodeProblemSummary> data) {
}
