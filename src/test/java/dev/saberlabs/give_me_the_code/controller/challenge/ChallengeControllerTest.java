package dev.saberlabs.give_me_the_code.controller.challenge;

import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChallengeControllerTest extends AbstractIntegrationTest {

    @Test
    void dailyReturnsTodaysCachedChallengeWithHateoasLinksWithoutCallingLeetCode() throws Exception {
        String token = registerAndGetToken("grace", "grace@example.com", null);
        Challenge today = challengeRepository.save(new Challenge("1", "Two Sum", "two-sum", Difficulty.EASY,
                "https://leetcode.com/problems/two-sum/", "<p>content</p>", LocalDate.now(ZoneOffset.UTC)));

        MvcResult asyncResult = mockMvc.perform(get("/api/challenges/daily").header("Authorization", "Bearer " + token))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(asyncResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Two Sum"))
                .andExpect(jsonPath("$.difficulty").value("EASY"))
                .andExpect(jsonPath("$._links.self.href").value(org.hamcrest.Matchers.endsWith(
                        "/api/challenges/" + today.getId())))
                .andExpect(jsonPath("$._links.record-attempt.href").exists());
    }

    @Test
    void byIdReturnsAStoredChallenge() throws Exception {
        String token = registerAndGetToken("heidi", "heidi@example.com", null);
        Challenge challenge = challengeRepository.save(new Challenge("2", "Add Two Numbers", "add-two-numbers",
                Difficulty.MEDIUM, "https://leetcode.com/problems/add-two-numbers/", "<p>content</p>",
                LocalDate.of(2026, 10, 1)));

        mockMvc.perform(get("/api/challenges/{id}", challenge.getId()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titleSlug").value("add-two-numbers"));
    }

    @Test
    void byIdWithAnUnknownIdIsNotFound() throws Exception {
        String token = registerAndGetToken("ivan", "ivan@example.com", null);

        mockMvc.perform(get("/api/challenges/{id}", 999_999L).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void byIdWithANonNumericIdIsABadRequestNotAServerError() throws Exception {
        String token = registerAndGetToken("judith", "judith@example.com", null);

        mockMvc.perform(get("/api/challenges/{id}", "not-a-number").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aDisallowedHttpMethodOnDailyIsAMethodNotAllowed() throws Exception {
        String token = registerAndGetToken("keiko", "keiko@example.com", null);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/challenges/daily")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed());
    }
}
