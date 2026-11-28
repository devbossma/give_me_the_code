package dev.saberlabs.give_me_the_code.support;

import dev.saberlabs.give_me_the_code.SharedMySqlContainer;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.Base64;

/** Base for every test that needs the real application wired against the one shared MySQL container. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest extends SharedMySqlContainer {

    /** A fixed 32-byte test key; the real JWT_SECRET env var is never read in tests. */
    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.secret",
                () -> Base64.getEncoder().encodeToString("test-jwt-secret-key-at-least-32-bytes!!".getBytes()));
    }

    @Autowired
    protected ChallengeRepository challengeRepository;
    @Autowired
    protected UserRepository userRepository;

    @AfterEach
    void cleanUpUsersAndChallenges() {
        userRepository.deleteAllInBatch();
        challengeRepository.deleteAllInBatch();
    }
}
