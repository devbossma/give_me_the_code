package dev.saberlabs.give_me_the_code.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * One attempt at one challenge by one user. {@code verifiedAgainstLeetCode} is {@code null}
 * unless the user has linked a LeetCode username and reported success: {@code true}/{@code false}
 * then records whether that problem's {@code titleSlug} actually showed up in their public
 * recent-AC-submissions list, without ever overriding what the user reported.
 */
@Entity
@Table(name = "user_history")
@Getter
@Setter
public class UserHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenge_id", nullable = false)
    private Challenge challenge;

    @Column(nullable = false)
    private boolean success;

    private Boolean verifiedAgainstLeetCode;

    @Column(nullable = false)
    private Instant attemptedAt;

    protected UserHistory() {
        // JPA
    }

    public UserHistory(User user, Challenge challenge, boolean success, Boolean verifiedAgainstLeetCode) {
        this.user = user;
        this.challenge = challenge;
        this.success = success;
        this.verifiedAgainstLeetCode = verifiedAgainstLeetCode;
        this.attemptedAt = Instant.now();
    }
}
