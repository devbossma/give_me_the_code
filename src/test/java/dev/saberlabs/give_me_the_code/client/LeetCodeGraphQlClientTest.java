package dev.saberlabs.give_me_the_code.client;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.graphql.client.HttpGraphQlClient;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Stubs the real {@code leetcode.com/graphql} endpoint with WireMock, so this suite never
 * depends on live internet access or risks getting rate-limited by the real service. A separate,
 * explicitly opt-in {@link LeetCodeGraphQlClientLiveSmokeTest} verifies the same queries against
 * the real endpoint.
 */
class LeetCodeGraphQlClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance().build();

    @AfterEach
    void resetStubs() {
        wireMock.resetAll();
    }

    private LeetCodeGraphQlClient newClient() {
        WebClient webClient = WebClient.builder().baseUrl(wireMock.baseUrl()).build();
        HttpGraphQlClient graphQlClient = HttpGraphQlClient.builder(webClient).build();
        return new LeetCodeGraphQlClient(graphQlClient);
    }

    @Test
    void fetchDailyChallengeParsesTheRealResponseShape() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("questionOfToday"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {
                          "data": {
                            "activeDailyCodingChallengeQuestion": {
                              "date": "2026-11-24",
                              "link": "/problems/two-sum/",
                              "question": {
                                "questionFrontendId": "1",
                                "title": "Two Sum",
                                "titleSlug": "two-sum",
                                "difficulty": "Easy"
                              }
                            }
                          }
                        }
                        """)));

        LeetCodeDailyChallenge daily = newClient().fetchDailyChallenge();

        assertThat(daily.date()).isEqualTo("2026-11-24");
        assertThat(daily.link()).isEqualTo("/problems/two-sum/");
        assertThat(daily.question().questionFrontendId()).isEqualTo("1");
        assertThat(daily.question().title()).isEqualTo("Two Sum");
        assertThat(daily.question().titleSlug()).isEqualTo("two-sum");
        assertThat(daily.question().difficulty()).isEqualTo("Easy");
    }

    @Test
    void fetchQuestionContentSendsTheTitleSlugVariable() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("questionContent"))
                .withRequestBody(containing("two-sum"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"question": {"content": "<p>Given an array...</p>"}}}
                        """)));

        String content = newClient().fetchQuestionContent("two-sum");

        assertThat(content).isEqualTo("<p>Given an array...</p>");
    }

    @Test
    void fetchRecentAcSubmissionSlugsReturnsJustTheSlugs() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("recentAcSubmissions"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"recentAcSubmissionList": [
                          {"title": "Two Sum", "titleSlug": "two-sum", "timestamp": "1700000000"},
                          {"title": "Add Two Numbers", "titleSlug": "add-two-numbers", "timestamp": "1700000100"}
                        ]}}
                        """)));

        List<String> slugs = newClient().fetchRecentAcSubmissionSlugs("some-user", 2);

        assertThat(slugs).containsExactly("two-sum", "add-two-numbers");
    }

    @Test
    void fetchRecentAcSubmissionsReturnsTheFullEntries() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("recentAcSubmissions"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"recentAcSubmissionList": [
                          {"title": "Two Sum", "titleSlug": "two-sum", "timestamp": "1700000000"}
                        ]}}
                        """)));

        List<RecentAcSubmission> submissions = newClient().fetchRecentAcSubmissions("some-user", 1);

        assertThat(submissions).hasSize(1);
        assertThat(submissions.get(0).title()).isEqualTo("Two Sum");
        assertThat(submissions.get(0).titleSlug()).isEqualTo("two-sum");
        assertThat(submissions.get(0).timestamp()).isEqualTo("1700000000");
    }

    @Test
    void fetchSolvedCountsParsesThePerDifficultyBreakdown() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("userProblemsSolved"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"matchedUser": {"submitStatsGlobal": {"acSubmissionNum": [
                          {"difficulty": "All", "count": 42},
                          {"difficulty": "Easy", "count": 20},
                          {"difficulty": "Medium", "count": 18},
                          {"difficulty": "Hard", "count": 4}
                        ]}}}}
                        """)));

        List<LeetCodeDifficultyCount> counts = newClient().fetchSolvedCounts("real-user");

        assertThat(counts).extracting(LeetCodeDifficultyCount::difficulty)
                .containsExactlyInAnyOrder("All", "Easy", "Medium", "Hard");
    }

    @Test
    void fetchSolvedCountsReturnsAnEmptyListForAnUnknownUsername() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("userProblemsSolved"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"matchedUser": null}}
                        """)));

        List<LeetCodeDifficultyCount> counts = newClient().fetchSolvedCounts("no-such-user");

        assertThat(counts).isEmpty();
    }

    @Test
    void fetchProblemsParsesTheTotalCountAndTheData() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("problemsetQuestionList"))
                .withRequestBody(containing("\"difficulty\":\"HARD\""))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"questionList": {"totalNum": 996, "data": [
                          {"frontendQuestionId": "4", "title": "Median of Two Sorted Arrays",
                           "titleSlug": "median-of-two-sorted-arrays", "difficulty": "Hard", "paidOnly": false}
                        ]}}}
                        """)));

        LeetCodeProblemPage page = newClient().fetchProblems(
                new LeetCodeProblemFilter("HARD", null, null, null, null, null), 0, 20);

        assertThat(page.totalNum()).isEqualTo(996);
        assertThat(page.data()).hasSize(1);
        assertThat(page.data().get(0).titleSlug()).isEqualTo("median-of-two-sorted-arrays");
        assertThat(page.data().get(0).frontendQuestionId()).isEqualTo("4");
        assertThat(page.data().get(0).difficulty()).isEqualTo("Hard");
        assertThat(page.data().get(0).paidOnly()).isFalse();
    }

    @Test
    void fetchProblemsOmitsEveryFilterWhenNoneIsGiven() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("problemsetQuestionList"))
                .withRequestBody(containing("\"filters\":{}"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"questionList": {"totalNum": 3600, "data": []}}}
                        """)));

        LeetCodeProblemPage page = newClient().fetchProblems(LeetCodeProblemFilter.NONE, 0, 20);

        assertThat(page.totalNum()).isEqualTo(3600);
    }

    @Test
    void fetchProblemsSendsTagsSearchPremiumAndSortWhenGiven() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("problemsetQuestionList"))
                .withRequestBody(containing("\"tags\":[\"dynamic-programming\"]"))
                .withRequestBody(containing("\"searchKeywords\":\"two sum\""))
                .withRequestBody(containing("\"premiumOnly\":true"))
                .withRequestBody(containing("\"orderBy\":\"AC_RATE\""))
                .withRequestBody(containing("\"sortOrder\":\"DESCENDING\""))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("""
                        {"data": {"questionList": {"totalNum": 1, "data": []}}}
                        """)));

        LeetCodeProblemFilter filter = new LeetCodeProblemFilter(null, List.of("dynamic-programming"),
                "two sum", true, "AC_RATE", "DESCENDING");

        LeetCodeProblemPage page = newClient().fetchProblems(filter, 0, 20);

        assertThat(page.totalNum()).isEqualTo(1);
    }

    @Test
    void aServerErrorPropagatesAsAWebClientResponseException() {
        wireMock.stubFor(post(urlEqualTo("/"))
                .withRequestBody(containing("questionOfToday"))
                .willReturn(aResponse().withStatus(500)));

        // This client was constructed directly (new, not through the Spring AOP proxy), so
        // @Retryable never engages here; see LeetCodeGraphQlClientRetryTest for retry behavior.
        assertThatThrownBy(() -> newClient().fetchDailyChallenge())
                .isInstanceOf(WebClientResponseException.class);
    }
}
