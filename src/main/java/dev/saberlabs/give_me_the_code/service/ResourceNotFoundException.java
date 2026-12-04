package dev.saberlabs.give_me_the_code.service;

/**
 * A looked-up resource genuinely doesn't exist (no such challenge, user, or LeetCode username).
 * Deliberately its own type rather than a generic {@code IllegalArgumentException}: that type is
 * also what the JDK itself throws for things like {@code Enum.valueOf} or {@code Long.parseLong}
 * on bad input, and a global handler mapping it to 404 would mislabel a real bug as a harmless
 * "not found" instead of surfacing it as the 500 it actually is.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
