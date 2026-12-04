package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemFilter;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.controller.leetcode.ProblemDto;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(996, List.of(
                new LeetCodeProblemSummary("4", "Median of Two Sorted Arrays",
                        "median-of-two-sorted-arrays", "Hard", false))));

        Page<ProblemDto> page = leetCodeProblemService.listProblems(
                Difficulty.HARD, null, null, null, PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isEqualTo(996);
        assertThat(page.getContent()).containsExactly(
                new ProblemDto("4", "Median of Two Sorted Arrays", "median-of-two-sorted-arrays",
                        Difficulty.HARD, false));
    }

    @Test
    void listProblemsForwardsDifficultyTagsSearchAndPremiumAsGiven() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        leetCodeProblemService.listProblems(Difficulty.EASY, List.of("array", "hash-table"), "two sum", true,
                PageRequest.of(0, 20));

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        LeetCodeProblemFilter filter = filterCaptor.getValue();
        assertThat(filter.difficulty()).isEqualTo("EASY");
        assertThat(filter.tags()).containsExactly("array", "hash-table");
        assertThat(filter.searchKeywords()).isEqualTo("two sum");
        assertThat(filter.premiumOnly()).isTrue();
    }

    @Test
    void listProblemsMapsARecognizedSortPropertyToLeetCodesOrderBy() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        leetCodeProblemService.listProblems(null, null, null, null,
                PageRequest.of(0, 20, Sort.by(Sort.Order.desc("acRate"))));

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        assertThat(filterCaptor.getValue().orderBy()).isEqualTo("AC_RATE");
        assertThat(filterCaptor.getValue().sortOrder()).isEqualTo("DESCENDING");
    }

    @Test
    void listProblemsIgnoresAnUnrecognizedSortPropertyInsteadOfFailing() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        leetCodeProblemService.listProblems(null, null, null, null,
                PageRequest.of(0, 20, Sort.by(Sort.Order.asc("title"))));

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        assertThat(filterCaptor.getValue().orderBy()).isNull();
        assertThat(filterCaptor.getValue().sortOrder()).isNull();
    }

    @Test
    void listProblemsPassesNoFilterWhenNothingIsGiven() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(3600, List.of()));
        ArgumentCaptor<LeetCodeProblemFilter> filterCaptor = ArgumentCaptor.forClass(LeetCodeProblemFilter.class);

        leetCodeProblemService.listProblems(null, null, null, null, PageRequest.of(0, 20));

        verify(leetCodeClient).fetchProblems(filterCaptor.capture(), anyInt(), anyInt());
        assertThat(filterCaptor.getValue()).isEqualTo(LeetCodeProblemFilter.NONE);
    }

    @Test
    void listProblemsTranslatesThePageNumberIntoASkipOffset() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));

        leetCodeProblemService.listProblems(null, null, null, null, PageRequest.of(2, 20));

        verify(leetCodeClient).fetchProblems(any(), org.mockito.ArgumentMatchers.eq(40), org.mockito.ArgumentMatchers.eq(20));
    }

    @Test
    void listProblemsClampsAnExcessivePageSize() {
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(0, List.of()));

        leetCodeProblemService.listProblems(null, null, null, null, PageRequest.of(0, 10_000));

        verify(leetCodeClient).fetchProblems(any(), org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq(100));
    }
}
