package dev.saberlabs.give_me_the_code.service;

public class EmailAlreadyTakenException extends RuntimeException {
    public EmailAlreadyTakenException(String email) {
        super("Email already registered: " + email);
    }
}
