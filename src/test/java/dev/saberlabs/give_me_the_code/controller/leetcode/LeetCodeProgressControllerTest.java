package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeDifficultyCount;
import dev.saberlabs.give_me_the_code.client.RecentAcSubmission;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@code LeetCodeClient} is mocked here rather than hitting the real {@code leetcode.com}: unlike
 * the daily-challenge endpoints, there is no database cache in front of this one, so every call
 * would otherwise be a live network request on every run of the regular test suite.
 */
class LeetCodeProgressControllerTest extends AbstractIntegrationTest {

    @MockitoBean
    private LeetCodeClient leetCodeClient;

    @Test
    void progressReturnsThePerDifficultyBreakdownWithHateoasLinks() throws Exception {
        String token = registerAndGetToken("xena", "xena@example.com", null);
        when(leetCodeClient.fetchSolvedCounts("real-leetcoder")).thenReturn(List.of(
                new LeetCodeDifficultyCount("All", 42),
                new LeetCodeDifficultyCount("Easy", 20),
                new LeetCodeDifficultyCount("Medium", 18),
                new LeetCodeDifficultyCount("Hard", 4)));

        mockMvc.perform(get("/api/leetcode/users/real-leetcoder/progress")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("real-leetcoder"))
                .andExpect(jsonPath("$.easySolved").value(20))
                .andExpect(jsonPath("$.mediumSolved").value(18))
                .andExpect(jsonPath("$.hardSolved").value(4))
                .andExpect(jsonPath("$.totalSolved").value(42))
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.recent-submissions.href").exists());
    }

    @Test
    void progressForAnUnknownLeetCodeUsernameIsNotFound() throws Exception {
        String token = registerAndGetToken("yusuf", "yusuf@example.com", null);
        when(leetCodeClient.fetchSolvedCounts("no-such-user")).thenReturn(List.of());

        mockMvc.perform(get("/api/leetcode/users/no-such-user/progress")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void progressRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/leetcode/users/real-leetcoder/progress"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void recentSubmissionsReturnsACollectionModelNotAPagedOne() throws Exception {
        String token = registerAndGetToken("zara", "zara@example.com", null);
        when(leetCodeClient.fetchRecentAcSubmissions(anyString(), anyInt())).thenReturn(List.of(
                new RecentAcSubmission("Two Sum", "two-sum", "1700000000")));

        mockMvc.perform(get("/api/leetcode/users/real-leetcoder/recent-submissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.recentSubmissionDtoList[0].titleSlug").value("two-sum"))
                .andExpect(jsonPath("$.page").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.progress.href").exists());
    }

    @Test
    void recentSubmissionsClampsAnExcessiveLimitBeforeCallingLeetCode() throws Exception {
        String token = registerAndGetToken("amir", "amir@example.com", null);
        when(leetCodeClient.fetchRecentAcSubmissions(anyString(), anyInt())).thenReturn(List.of());
        ArgumentCaptor<Integer> limitCaptor = ArgumentCaptor.forClass(Integer.class);

        mockMvc.perform(get("/api/leetcode/users/real-leetcoder/recent-submissions")
                        .param("limit", "10000")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(leetCodeClient).fetchRecentAcSubmissions(org.mockito.ArgumentMatchers.eq("real-leetcoder"),
                limitCaptor.capture());
        org.assertj.core.api.Assertions.assertThat(limitCaptor.getValue()).isEqualTo(100);
    }

    @Test
    void aNonNumericLimitIsABadRequestNotAServerError() throws Exception {
        String token = registerAndGetToken("csaba", "csaba@example.com", null);

        mockMvc.perform(get("/api/leetcode/users/real-leetcoder/recent-submissions")
                        .param("limit", "not-a-number")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aDisallowedHttpMethodOnProgressIsAMethodNotAllowed() throws Exception {
        String token = registerAndGetToken("deja", "deja@example.com", null);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/leetcode/users/real-leetcoder/progress")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed());
    }
}
