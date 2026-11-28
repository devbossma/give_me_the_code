package dev.saberlabs.give_me_the_code.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * {@code leetcodeUsername} is deliberately optional: linking a real LeetCode account unlocks
 * cross-checking a self-reported attempt against that user's public submission history, but the
 * core feature (recording an attempt) works without one.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    /** A bcrypt hash, never the raw password. */
    @Column(nullable = false)
    private String password;

    @Column(nullable = false, unique = true)
    private String email;

    private String leetcodeUsername;

    protected User() {
        // JPA
    }

    public User(String username, String password, String email, String leetcodeUsername) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.leetcodeUsername = leetcodeUsername;
    }
}
