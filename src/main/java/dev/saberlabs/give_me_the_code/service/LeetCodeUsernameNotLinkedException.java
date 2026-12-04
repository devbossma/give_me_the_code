package dev.saberlabs.give_me_the_code.service;

/**
 * The caller's profile exists, but has no linked LeetCode username, so a request that depends on
 * one (e.g. fetching real progress) cannot be fulfilled yet. A 409, not a 404: the resource this
 * request targets ({@code /api/me/...}) does exist, it just can't be satisfied until the caller
 * fixes a precondition (linking an account), which is exactly what 409 Conflict means.
 */
public class LeetCodeUsernameNotLinkedException extends RuntimeException {
    public LeetCodeUsernameNotLinkedException(String message) {
        super(message);
    }
}
