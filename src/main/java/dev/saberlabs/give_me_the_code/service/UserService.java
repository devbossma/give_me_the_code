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

    /** @throws ResourceNotFoundException if no such username exists */
    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No such user: " + username));
    }

    public boolean hasLinkedLeetCodeUsername(String username) {
        return getByUsername(username).getLeetcodeUsername() != null;
    }

    /** For anything that can only work once a LeetCode account is linked, like fetching real progress. */
    public String requireLinkedLeetCodeUsername(String username) {
        String leetcodeUsername = getByUsername(username).getLeetcodeUsername();
        if (leetcodeUsername == null) {
            throw new LeetCodeUsernameNotLinkedException(
                    "No LeetCode username linked yet; add one via PATCH /api/me/leetcode-username");
        }
        return leetcodeUsername;
    }

    /**
     * leetcodeUsername is never verified against LeetCode itself at link time (there is no
     * official account-linking API to check it with - see the README), so anyone can claim any
     * username here on good faith. What this app does enforce: the same leetcodeUsername can't
     * be linked to two different accounts of this app at once, since that would let two users
     * each take credit for the same real LeetCode account's solved problems.
     */
    @Transactional
    public User linkLeetCodeUsername(String username, String leetcodeUsername) {
        User user = getByUsername(username);
        userRepository.findByLeetcodeUsername(leetcodeUsername)
                .filter(existingOwner -> !existingOwner.getId().equals(user.getId()))
                .ifPresent(existingOwner -> {
                    throw new LeetCodeUsernameAlreadyLinkedException(
                            "LeetCode username already linked to another account: " + leetcodeUsername);
                });
        user.setLeetcodeUsername(leetcodeUsername);
        return userRepository.save(user);
    }
}
