package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** {@code LeetCodeClient} is mocked so this never makes a live call to the real LeetCode API. */
class LeetCodeProblemControllerTest extends AbstractIntegrationTest {

    @MockitoBean
    private LeetCodeClient leetCodeClient;

    @Test
    void problemsReturnsAGenuinelyPagedResultWithTheRealTotalCount() throws Exception {
        String token = registerAndGetToken("wade", "wade@example.com", null);
        when(leetCodeClient.fetchProblems(eq("HARD"), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(996,
                List.of(new LeetCodeProblemSummary("4", "Median of Two Sorted Arrays",
                        "median-of-two-sorted-arrays", "Hard", false))));

        mockMvc.perform(get("/api/leetcode/problems")
                        .param("difficulty", "HARD")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(996))
                .andExpect(jsonPath("$._embedded.problemDtoList[0].titleSlug").value("median-of-two-sorted-arrays"))
                .andExpect(jsonPath("$._embedded.problemDtoList[0].difficulty").value("HARD"));
    }

    @Test
    void problemsWithNoDifficultyParamPassesNoFilter() throws Exception {
        String token = registerAndGetToken("xiu", "xiu@example.com", null);
        when(leetCodeClient.fetchProblems(isNull(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(3600, List.of()));

        mockMvc.perform(get("/api/leetcode/problems").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3600));
    }

    @Test
    void problemsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/leetcode/problems"))
                .andExpect(status().isUnauthorized());
    }
}
