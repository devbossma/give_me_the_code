package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    private final User user = new User("alice", "hash", "alice@example.com", null);

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
    }

    @Test
    void getByUsernameReturnsTheUser() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        assertThat(userService.getByUsername("alice")).isSameAs(user);
    }

    @Test
    void getByUsernameFailsForAnUnknownUsername() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getByUsername("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void hasLinkedLeetCodeUsernameIsFalseWhenNoneIsSet() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        assertThat(userService.hasLinkedLeetCodeUsername("alice")).isFalse();
    }

    @Test
    void hasLinkedLeetCodeUsernameIsTrueOnceOneIsSet() {
        User linked = new User("alice", "hash", "alice@example.com", "real-alice-on-leetcode");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(linked));

        assertThat(userService.hasLinkedLeetCodeUsername("alice")).isTrue();
    }

    @Test
    void linkLeetCodeUsernameSetsItAndSaves() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        User result = userService.linkLeetCodeUsername("alice", "real-alice-on-leetcode");

        assertThat(result.getLeetcodeUsername()).isEqualTo("real-alice-on-leetcode");
    }

    @Test
    void requireLinkedLeetCodeUsernameReturnsItWhenPresent() {
        User linked = new User("alice", "hash", "alice@example.com", "real-alice-on-leetcode");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(linked));

        assertThat(userService.requireLinkedLeetCodeUsername("alice")).isEqualTo("real-alice-on-leetcode");
    }

    @Test
    void requireLinkedLeetCodeUsernameFailsWhenNoneIsLinked() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.requireLinkedLeetCodeUsername("alice"))
                .isInstanceOf(LeetCodeUsernameNotLinkedException.class);
    }
}
