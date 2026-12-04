package dev.saberlabs.give_me_the_code.controller.history;

import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HistoryControllerTest extends AbstractIntegrationTest {

    private Challenge seedChallenge() {
        return challengeRepository.save(new Challenge("1", "Two Sum", "two-sum", Difficulty.EASY,
                "https://leetcode.com/problems/two-sum/", "<p>content</p>", LocalDate.of(2026, 11, 1)));
    }

    @Test
    void recordingAnAttemptReturnsItWithHateoasLinks() throws Exception {
        String token = registerAndGetToken("judy", "judy@example.com", null);
        Challenge challenge = seedChallenge();

        mockMvc.perform(post("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.verifiedAgainstLeetCode").doesNotExist())
                .andExpect(jsonPath("$._links.challenge.href").exists())
                .andExpect(jsonPath("$._links.history.href").exists());
    }

    @Test
    void recordingAnAttemptWithNoLinkedLeetCodeUsernameOffersALinkToAddOne() throws Exception {
        String token = registerAndGetToken("quentin", "quentin@example.com", null);
        Challenge challenge = seedChallenge();

        mockMvc.perform(post("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._links.add-leetcode-username.href").exists());
    }

    @Test
    void recordingAnAttemptWithALinkedLeetCodeUsernameOmitsTheAddUsernameLink() throws Exception {
        String token = registerAndGetToken("rupert", "rupert@example.com", "real-rupert-on-leetcode");
        Challenge challenge = seedChallenge();

        mockMvc.perform(post("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._links.add-leetcode-username").doesNotExist());
    }

    @Test
    void recordingAnAttemptForAnUnknownChallengeIsNotFound() throws Exception {
        String token = registerAndGetToken("mallory", "mallory@example.com", null);

        mockMvc.perform(post("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordAttemptRequest(999_999L, true))))
                .andExpect(status().isNotFound());
    }

    @Test
    void myHistoryOnlyEverShowsTheAuthenticatedUsersOwnAttempts() throws Exception {
        String aliceToken = registerAndGetToken("niaj", "niaj@example.com", null);
        String bobToken = registerAndGetToken("oscar", "oscar@example.com", null);
        Challenge challenge = seedChallenge();

        mockMvc.perform(post("/api/history").header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), true))));
        mockMvc.perform(post("/api/history").header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), false))));

        mockMvc.perform(get("/api/history/me").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$._embedded.userHistoryDtoList[0].success").value(true));
    }

    @Test
    void myStatsCountsAttemptedSucceededAndFailed() throws Exception {
        String token = registerAndGetToken("peggy", "peggy@example.com", null);
        Challenge challenge = seedChallenge();

        mockMvc.perform(post("/api/history").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), true))));
        mockMvc.perform(post("/api/history").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RecordAttemptRequest(challenge.getId(), false))));

        mockMvc.perform(get("/api/history/me/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attempted").value(2))
                .andExpect(jsonPath("$.succeeded").value(1))
                .andExpect(jsonPath("$.failed").value(1))
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.add-leetcode-username.href").exists());
    }

    @Test
    void myStatsOmitsTheAddUsernameLinkOnceOneIsLinked() throws Exception {
        String token = registerAndGetToken("sybil", "sybil@example.com", "real-sybil-on-leetcode");

        mockMvc.perform(get("/api/history/me/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.add-leetcode-username").doesNotExist());
    }

    @Test
    void recordingWithAMalformedJsonBodyIsABadRequestNotAServerError() throws Exception {
        String token = registerAndGetToken("tariq", "tariq@example.com", null);

        mockMvc.perform(post("/api/history")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-valid-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aDisallowedHttpMethodOnHistoryIsAMethodNotAllowed() throws Exception {
        String token = registerAndGetToken("ursula", "ursula@example.com", null);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed());
    }
}
