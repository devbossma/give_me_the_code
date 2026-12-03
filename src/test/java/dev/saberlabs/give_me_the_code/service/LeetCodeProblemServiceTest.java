package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.controller.leetcode.ProblemDto;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeetCodeProblemServiceTest {

    @Mock
    private LeetCodeClient leetCodeClient;

    private LeetCodeProblemService leetCodeProblemService;

    @BeforeEach
    void setUp() {
        leetCodeProblemService = new LeetCodeProblemService(leetCodeClient);
    }

    @Test
    void listProblemsMapsEachEntryAndCarriesTheRealTotalCount() {
        when(leetCodeClient.fetchProblems("HARD", 0, 20)).thenReturn(new LeetCodeProblemPage(996, List.of(
                new LeetCodeProblemSummary("4", "Median of Two Sorted Arrays",
                        "median-of-two-sorted-arrays", "Hard", false))));

        Page<ProblemDto> page = leetCodeProblemService.listProblems(Difficulty.HARD, PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isEqualTo(996);
        assertThat(page.getContent()).containsExactly(
                new ProblemDto("4", "Median of Two Sorted Arrays", "median-of-two-sorted-arrays",
                        Difficulty.HARD, false));
    }

    @Test
    void listProblemsPassesNoFilterWhenDifficultyIsNull() {
        when(leetCodeClient.fetchProblems(null, 0, 20)).thenReturn(new LeetCodeProblemPage(3600, List.of()));

        leetCodeProblemService.listProblems(null, PageRequest.of(0, 20));

        verify(leetCodeClient).fetchProblems(null, 0, 20);
    }

    @Test
    void listProblemsTranslatesThePageNumberIntoASkipOffset() {
        when(leetCodeClient.fetchProblems(null, 40, 20)).thenReturn(new LeetCodeProblemPage(0, List.of()));

        leetCodeProblemService.listProblems(null, PageRequest.of(2, 20));

        verify(leetCodeClient).fetchProblems(null, 40, 20);
    }

    @Test
    void listProblemsClampsAnExcessivePageSize() {
        when(leetCodeClient.fetchProblems(null, 0, 100)).thenReturn(new LeetCodeProblemPage(0, List.of()));

        leetCodeProblemService.listProblems(null, PageRequest.of(0, 10_000));

        verify(leetCodeClient).fetchProblems(null, 0, 100);
    }
}
