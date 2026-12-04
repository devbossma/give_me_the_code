package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.controller.history.HistoryStats;
import dev.saberlabs.give_me_the_code.controller.history.RecordAttemptRequest;
import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.repository.UserHistoryRepository;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ChallengeRepository challengeRepository;
    @Mock
    private UserHistoryRepository userHistoryRepository;
    @Mock
    private LeetCodeClient leetCodeClient;

    private HistoryService historyService;

    private final User user = new User("alice", "hash", "alice@example.com", null);
    private final Challenge challenge = new Challenge("1", "Two Sum", "two-sum", Difficulty.EASY,
            "https://leetcode.com/problems/two-sum/", "content", LocalDate.of(2026, 11, 1));

    @BeforeEach
    void setUp() {
        historyService = new HistoryService(userRepository, challengeRepository, userHistoryRepository, leetCodeClient);
    }

    @Test
    void recordingAFailedAttemptNeverChecksLeetCodeAtAll() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(userHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserHistory result = historyService.recordAttempt("alice", new RecordAttemptRequest(1L, false));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getVerifiedAgainstLeetCode()).isNull();
    }

    @Test
    void recordingASuccessWithNoLinkedLeetCodeAccountSkipsVerification() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(userHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserHistory result = historyService.recordAttempt("alice", new RecordAttemptRequest(1L, true));

        assertThat(result.getVerifiedAgainstLeetCode()).isNull();
    }

    @Test
    void recordingASuccessWithALinkedAccountVerifiesAgainstRecentAcSubmissions() {
        User linkedUser = new User("alice", "hash", "alice@example.com", "real-alice-on-leetcode");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(linkedUser));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(leetCodeClient.fetchRecentAcSubmissionSlugs("real-alice-on-leetcode", 20))
                .thenReturn(List.of("two-sum", "add-two-numbers"));
        when(userHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserHistory result = historyService.recordAttempt("alice", new RecordAttemptRequest(1L, true));

        assertThat(result.getVerifiedAgainstLeetCode()).isTrue();
    }

    @Test
    void verificationIsFalseWhenTheSlugIsNotInRecentAcSubmissions() {
        User linkedUser = new User("alice", "hash", "alice@example.com", "real-alice-on-leetcode");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(linkedUser));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(leetCodeClient.fetchRecentAcSubmissionSlugs("real-alice-on-leetcode", 20))
                .thenReturn(List.of("some-other-problem"));
        when(userHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserHistory result = historyService.recordAttempt("alice", new RecordAttemptRequest(1L, true));

        assertThat(result.getVerifiedAgainstLeetCode()).isFalse();
    }

    @Test
    void aLeetCodeFailureDuringVerificationStillLetsTheAttemptBeRecorded() {
        User linkedUser = new User("alice", "hash", "alice@example.com", "real-alice-on-leetcode");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(linkedUser));
        when(challengeRepository.findById(1L)).thenReturn(Optional.of(challenge));
        when(leetCodeClient.fetchRecentAcSubmissionSlugs(any(), anyInt()))
                .thenThrow(new RuntimeException("LeetCode is down"));
        ArgumentCaptor<UserHistory> savedCaptor = ArgumentCaptor.forClass(UserHistory.class);
        when(userHistoryRepository.save(savedCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        UserHistory result = historyService.recordAttempt("alice", new RecordAttemptRequest(1L, true));

        assertThat(result.isSuccess()).isTrue();
        assertThat(savedCaptor.getValue().getVerifiedAgainstLeetCode()).isNull();
    }

    @Test
    void recordingAnAttemptForAnUnknownChallengeFails() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(challengeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> historyService.recordAttempt("alice", new RecordAttemptRequest(999L, true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void statsForAddsUpAttemptedSucceededAndFailed() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(userHistoryRepository.countByUser(user)).thenReturn(5L);
        when(userHistoryRepository.countByUserAndSuccessTrue(user)).thenReturn(3L);

        HistoryStats stats = historyService.statsFor("alice");

        assertThat(stats).isEqualTo(new HistoryStats(5, 3, 2));
    }
}
