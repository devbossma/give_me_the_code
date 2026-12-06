package dev.saberlabs.give_me_the_code.controller.auth;

/** The bearer token returned by register/login; {@code tokenType} is always {@code "Bearer"}. */
public record AuthResponse(String token, String tokenType) {

    public static AuthResponse bearer(String token) {
        return new AuthResponse(token, "Bearer");
    }
}
