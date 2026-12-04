package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemFilter;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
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
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(996,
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
    void problemsWithNoFiltersPassesNoFilter() throws Exception {
        String token = registerAndGetToken("xiu", "xiu@example.com", null);
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(3600, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        mockMvc.perform(get("/api/leetcode/problems").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3600));

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        assertThat(filterCaptor.getValue()).isEqualTo(LeetCodeProblemFilter.NONE);
    }

    @Test
    void problemsForwardsTagsSearchAndPaidOnlyQueryParams() throws Exception {
        String token = registerAndGetToken("yara", "yara@example.com", null);
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        mockMvc.perform(get("/api/leetcode/problems")
                        .param("tags", "array,dynamic-programming")
                        .param("search", "two sum")
                        .param("paidOnly", "true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        LeetCodeProblemFilter filter = filterCaptor.getValue();
        assertThat(filter.tags()).containsExactly("array", "dynamic-programming");
        assertThat(filter.searchKeywords()).isEqualTo("two sum");
        assertThat(filter.premiumOnly()).isTrue();
    }

    @Test
    void problemsMapsTheSortQueryParamToLeetCodesOrderBy() throws Exception {
        String token = registerAndGetToken("zane", "zane@example.com", null);
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        mockMvc.perform(get("/api/leetcode/problems")
                        .param("sort", "acRate,desc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        assertThat(filterCaptor.getValue().orderBy()).isEqualTo("AC_RATE");
        assertThat(filterCaptor.getValue().sortOrder()).isEqualTo("DESCENDING");
    }

    @Test
    void problemsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/leetcode/problems"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anInvalidDifficultyValueIsABadRequestNotAServerError() throws Exception {
        String token = registerAndGetToken("beatriz", "beatriz@example.com", null);

        mockMvc.perform(get("/api/leetcode/problems")
                        .param("difficulty", "NOT_A_DIFFICULTY")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
