package dev.saberlabs.give_me_the_code.client;

import org.springframework.graphql.client.GraphQlClientException;
import org.springframework.graphql.client.HttpGraphQlClient;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Talks to LeetCode's real GraphQL endpoint, blocking (via {@code retrieveSync}) because every
 * caller here already runs off the servlet request thread: the daily {@code @Scheduled} refresh
 * runs on its own scheduler thread, and {@code ChallengeSyncService}'s on-demand fallback wraps
 * this in {@code @Async} itself rather than mixing two different asynchronous models together.
 *
 * <p>{@code @Retryable} covers transient failures (a 429, a brief 5xx) with backoff before giving
 * up; the caller decides what to do once retries are exhausted (typically: serve a stale cached
 * value rather than fail the whole request).
 */
@Component
public class LeetCodeGraphQlClient implements LeetCodeClient {

    private static final String DAILY_CHALLENGE_QUERY = """
            query questionOfToday {
              activeDailyCodingChallengeQuestion {
                date
                link
                question {
                  questionFrontendId
                  title
                  titleSlug
                  difficulty
                }
              }
            }
            """;

    private static final String QUESTION_CONTENT_QUERY = """
            query questionContent($titleSlug: String!) {
              question(titleSlug: $titleSlug) {
                content
              }
            }
            """;

    private static final String RECENT_AC_SUBMISSIONS_QUERY = """
            query recentAcSubmissions($username: String!, $limit: Int!) {
              recentAcSubmissionList(username: $username, limit: $limit) {
                title
                titleSlug
                timestamp
              }
            }
            """;

    /**
     * {@code matchedUser} (and therefore this whole path) resolves to {@code null} rather than a
     * GraphQL error for a username LeetCode doesn't recognize, which {@code retrieveSync} turns
     * into an empty list rather than throwing — exactly the signal {@code LeetCodeProgressService}
     * uses to tell "no such user" apart from "user solved nothing".
     */
    private static final String SOLVED_COUNTS_QUERY = """
            query userProblemsSolved($username: String!) {
              matchedUser(username: $username) {
                submitStatsGlobal {
                  acSubmissionNum {
                    difficulty
                    count
                  }
                }
              }
            }
            """;

    /** {@code categorySlug: ""} is LeetCode's own value for "all problems", not algorithms-only. */
    private static final String PROBLEM_LIST_QUERY = """
            query problemsetQuestionList($skip: Int, $limit: Int, $filters: QuestionListFilterInput) {
              questionList(categorySlug: "", skip: $skip, limit: $limit, filters: $filters) {
                totalNum
                data {
                  frontendQuestionId: questionFrontendId
                  title
                  titleSlug
                  difficulty
                  paidOnly: isPaidOnly
                }
              }
            }
            """;

    private final HttpGraphQlClient graphQlClient;

    public LeetCodeGraphQlClient(HttpGraphQlClient leetCodeGraphQlClient) {
        this.graphQlClient = leetCodeGraphQlClient;
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public LeetCodeDailyChallenge fetchDailyChallenge() {
        return graphQlClient.document(DAILY_CHALLENGE_QUERY)
                .retrieveSync("activeDailyCodingChallengeQuestion")
                .toEntity(LeetCodeDailyChallenge.class);
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public String fetchQuestionContent(String titleSlug) {
        return graphQlClient.document(QUESTION_CONTENT_QUERY)
                .variable("titleSlug", titleSlug)
                .retrieveSync("question.content")
                .toEntity(String.class);
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public List<String> fetchRecentAcSubmissionSlugs(String leetcodeUsername, int limit) {
        return fetchRecentAcSubmissionsRaw(leetcodeUsername, limit).stream()
                .map(RecentAcSubmission::titleSlug)
                .toList();
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public List<RecentAcSubmission> fetchRecentAcSubmissions(String leetcodeUsername, int limit) {
        return fetchRecentAcSubmissionsRaw(leetcodeUsername, limit);
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public List<LeetCodeDifficultyCount> fetchSolvedCounts(String leetcodeUsername) {
        return graphQlClient.document(SOLVED_COUNTS_QUERY)
                .variable("username", leetcodeUsername)
                .retrieveSync("matchedUser.submitStatsGlobal.acSubmissionNum")
                .toEntityList(LeetCodeDifficultyCount.class);
    }

    @Override
    @Retryable(retryFor = {WebClientResponseException.class, GraphQlClientException.class}, maxAttempts = 3,
            backoff = @Backoff(delay = 500, multiplier = 2))
    public LeetCodeProblemPage fetchProblems(LeetCodeProblemFilter filter, int skip, int limit) {
        return graphQlClient.document(PROBLEM_LIST_QUERY)
                .variable("skip", skip)
                .variable("limit", limit)
                .variable("filters", toFiltersMap(filter))
                .retrieveSync("questionList")
                .toEntity(LeetCodeProblemPage.class);
    }

    private static Map<String, Object> toFiltersMap(LeetCodeProblemFilter filter) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (filter.difficulty() != null) {
            map.put("difficulty", filter.difficulty());
        }
        if (filter.tags() != null && !filter.tags().isEmpty()) {
            map.put("tags", filter.tags());
        }
        if (filter.searchKeywords() != null && !filter.searchKeywords().isBlank()) {
            map.put("searchKeywords", filter.searchKeywords());
        }
        if (filter.premiumOnly() != null) {
            map.put("premiumOnly", filter.premiumOnly());
        }
        if (filter.orderBy() != null) {
            map.put("orderBy", filter.orderBy());
        }
        if (filter.sortOrder() != null) {
            map.put("sortOrder", filter.sortOrder());
        }
        return map;
    }

    private List<RecentAcSubmission> fetchRecentAcSubmissionsRaw(String leetcodeUsername, int limit) {
        return graphQlClient.document(RECENT_AC_SUBMISSIONS_QUERY)
                .variable("username", leetcodeUsername)
                .variable("limit", limit)
                .retrieveSync("recentAcSubmissionList")
                .toEntityList(RecentAcSubmission.class);
    }
}
