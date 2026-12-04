package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeDifficultyCount;
import dev.saberlabs.give_me_the_code.client.RecentAcSubmission;
import dev.saberlabs.give_me_the_code.controller.leetcode.LeetCodeProgressDto;
import dev.saberlabs.give_me_the_code.controller.leetcode.RecentSubmissionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeetCodeProgressServiceTest {

    @Mock
    private LeetCodeClient leetCodeClient;

    private LeetCodeProgressService leetCodeProgressService;

    @BeforeEach
    void setUp() {
        leetCodeProgressService = new LeetCodeProgressService(leetCodeClient);
    }

    @Test
    void progressForMapsEachDifficultyToItsOwnField() {
        when(leetCodeClient.fetchSolvedCounts("real-user")).thenReturn(List.of(
                new LeetCodeDifficultyCount("All", 42),
                new LeetCodeDifficultyCount("Easy", 20),
                new LeetCodeDifficultyCount("Medium", 18),
                new LeetCodeDifficultyCount("Hard", 4)));

        LeetCodeProgressDto progress = leetCodeProgressService.progressFor("real-user");

        assertThat(progress).isEqualTo(new LeetCodeProgressDto("real-user", 20, 18, 4, 42));
    }

    @Test
    void progressForFailsForAnUnknownUsername() {
        when(leetCodeClient.fetchSolvedCounts("ghost")).thenReturn(List.of());

        assertThatThrownBy(() -> leetCodeProgressService.progressFor("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void recentSubmissionsForConvertsTheEpochTimestamp() {
        when(leetCodeClient.fetchRecentAcSubmissions(eq("real-user"), anyInt())).thenReturn(List.of(
                new RecentAcSubmission("Two Sum", "two-sum", "1700000000")));

        List<RecentSubmissionDto> submissions = leetCodeProgressService.recentSubmissionsFor("real-user", 20);

        assertThat(submissions).containsExactly(
                new RecentSubmissionDto("Two Sum", "two-sum", Instant.ofEpochSecond(1700000000L)));
    }

    @Test
    void recentSubmissionsForClampsAnExcessiveLimitBeforeCallingLeetCode() {
        when(leetCodeClient.fetchRecentAcSubmissions("real-user", 100)).thenReturn(List.of());

        leetCodeProgressService.recentSubmissionsFor("real-user", 10_000);

        org.mockito.Mockito.verify(leetCodeClient).fetchRecentAcSubmissions("real-user", 100);
    }

    @Test
    void recentSubmissionsForClampsANonPositiveLimitUpToOne() {
        when(leetCodeClient.fetchRecentAcSubmissions("real-user", 1)).thenReturn(List.of());

        leetCodeProgressService.recentSubmissionsFor("real-user", 0);

        org.mockito.Mockito.verify(leetCodeClient).fetchRecentAcSubmissions("real-user", 1);
    }
}
