package dev.saberlabs.give_me_the_code.service;

/**
 * This app never verifies a linked LeetCode username against LeetCode itself (there is no
 * official account-linking/OAuth API to do that with - see the README), so the one thing it can
 * and does enforce is that two different accounts here can't both claim the same one. Without
 * this, two users could link the same real LeetCode account and each take credit for the other's
 * solved problems via the recent-submissions cross-check.
 */
public class LeetCodeUsernameAlreadyLinkedException extends RuntimeException {
    public LeetCodeUsernameAlreadyLinkedException(String message) {
        super(message);
    }
}
