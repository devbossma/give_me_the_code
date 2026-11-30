package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Profile concerns for the authenticated user, kept apart from {@link AuthService}'s register/login. */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("No such user: " + username));
    }

    public boolean hasLinkedLeetCodeUsername(String username) {
        return getByUsername(username).getLeetcodeUsername() != null;
    }

    @Transactional
    public User linkLeetCodeUsername(String username, String leetcodeUsername) {
        User user = getByUsername(username);
        user.setLeetcodeUsername(leetcodeUsername);
        return userRepository.save(user);
    }
}
