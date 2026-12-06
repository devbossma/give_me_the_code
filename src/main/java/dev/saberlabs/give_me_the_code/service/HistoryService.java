package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.controller.history.HistoryStats;
import dev.saberlabs.give_me_the_code.controller.history.RecordAttemptRequest;
import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.repository.UserHistoryRepository;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records attempts and answers history/stats queries for the authenticated user, named by
 * username rather than id: controllers only ever have the JWT's subject to work with.
 */
@Service
public class HistoryService {

    private static final Logger log = LoggerFactory.getLogger(HistoryService.class);

    private final UserRepository userRepository;
    private final ChallengeRepository challengeRepository;
    private final UserHistoryRepository userHistoryRepository;
    private final LeetCodeClient leetCodeClient;

    public HistoryService(UserRepository userRepository, ChallengeRepository challengeRepository,
                           UserHistoryRepository userHistoryRepository, LeetCodeClient leetCodeClient) {
        this.userRepository = userRepository;
        this.challengeRepository = challengeRepository;
        this.userHistoryRepository = userHistoryRepository;
        this.leetCodeClient = leetCodeClient;
    }

    /**
     * @param username the caller's own username (from the JWT, never the request body)
     * @param request  which challenge, and whether the caller is reporting success
     * @return the saved attempt; {@code verifiedAgainstLeetCode} is only ever set when the
     *         caller has a linked LeetCode username and reported success
     * @throws ResourceNotFoundException if the username or the challengeId doesn't exist
     */
    @Transactional
    public UserHistory recordAttempt(String username, RecordAttemptRequest request) {
        User user = findUser(username);
        Challenge challenge = challengeRepository.findById(request.challengeId())
                .orElseThrow(() -> new ResourceNotFoundException("No such challenge: " + request.challengeId()));

        Boolean verified = null;
        if (request.success() && user.getLeetcodeUsername() != null) {
            verified = verifyAgainstLeetCode(user.getLeetcodeUsername(), challenge.getTitleSlug());
        }

        return userHistoryRepository.save(new UserHistory(user, challenge, request.success(), verified));
    }

    public Page<UserHistory> historyFor(String username, Pageable pageable) {
        return userHistoryRepository.findByUser(findUser(username), pageable);
    }

    public HistoryStats statsFor(String username) {
        User user = findUser(username);
        long attempted = userHistoryRepository.countByUser(user);
        long succeeded = userHistoryRepository.countByUserAndSuccessTrue(user);
        return new HistoryStats(attempted, succeeded, attempted - succeeded);
    }

    /**
     * Never lets a LeetCode failure stop the attempt from being recorded: this is an enrichment,
     * not a precondition. {@code null} means "couldn't check," not "not solved."
     */
    private Boolean verifyAgainstLeetCode(String leetcodeUsername, String titleSlug) {
        try {
            return leetCodeClient.fetchRecentAcSubmissionSlugs(leetcodeUsername, 20).contains(titleSlug);
        } catch (Exception e) {
            log.warn("Could not verify attempt against LeetCode's public record for user '{}'", leetcodeUsername, e);
            return null;
        }
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No such user: " + username));
    }
}
