package dev.saberlabs.give_me_the_code.support;

import dev.saberlabs.give_me_the_code.SharedMySqlContainer;
import dev.saberlabs.give_me_the_code.controller.auth.AuthResponse;
import dev.saberlabs.give_me_the_code.controller.auth.RegisterRequest;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.repository.UserHistoryRepository;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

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
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected ChallengeRepository challengeRepository;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected UserHistoryRepository userHistoryRepository;

    @AfterEach
    void cleanUpHistoryUsersAndChallenges() {
        userHistoryRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        challengeRepository.deleteAllInBatch();
    }

    /** Registers a fresh user through the real endpoint and returns their bearer token. */
    protected String registerAndGetToken(String username, String email, String leetcodeUsername) throws Exception {
        String body = objectMapper.writeValueAsString(
                new RegisterRequest(username, "hunter2222", email, leetcodeUsername));
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(response, AuthResponse.class).token();
    }
}
