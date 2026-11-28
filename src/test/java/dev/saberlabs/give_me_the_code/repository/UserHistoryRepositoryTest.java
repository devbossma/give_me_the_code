package dev.saberlabs.give_me_the_code.repository;

import dev.saberlabs.give_me_the_code.SharedMySqlContainer;
import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserHistoryRepositoryTest extends SharedMySqlContainer {

    @Autowired
    private UserHistoryRepository userHistoryRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChallengeRepository challengeRepository;

    @Test
    void findsOnlyTheGivenUsersHistoryAndCountsAttemptsAndSuccesses() {
        User alice = userRepository.save(new User("alice-hist", "hash", "alice-hist@example.com", null));
        User bob = userRepository.save(new User("bob-hist", "hash", "bob-hist@example.com", null));
        Challenge challenge = challengeRepository.save(new Challenge("1", "Two Sum", "two-sum-hist",
                Difficulty.EASY, "https://leetcode.com/problems/two-sum/", "content", LocalDate.of(2026, 11, 1)));

        userHistoryRepository.save(new UserHistory(alice, challenge, true, null));
        userHistoryRepository.save(new UserHistory(alice, challenge, false, null));
        userHistoryRepository.save(new UserHistory(bob, challenge, true, null));

        assertThat(userHistoryRepository.findByUser(alice, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(2);
        assertThat(userHistoryRepository.countByUser(alice)).isEqualTo(2);
        assertThat(userHistoryRepository.countByUserAndSuccessTrue(alice)).isEqualTo(1);
        assertThat(userHistoryRepository.countByUser(bob)).isEqualTo(1);
    }
}
