package dev.saberlabs.give_me_the_code.controller.user;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeDifficultyCount;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerTest extends AbstractIntegrationTest {

    @MockitoBean
    private LeetCodeClient leetCodeClient;

    @Test
    void myProfileOffersAnAddUsernameLinkWhenNoneIsLinkedYet() throws Exception {
        String token = registerAndGetToken("tina", "tina@example.com", null);

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.add-leetcode-username.href").exists());
    }

    @Test
    void myProfileOffersAnUpdateUsernameLinkOnceOneIsLinked() throws Exception {
        String token = registerAndGetToken("ulrich", "ulrich@example.com", "real-ulrich-on-leetcode");

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("real-ulrich-on-leetcode"))
                .andExpect(jsonPath("$._links.update-leetcode-username.href").exists())
                .andExpect(jsonPath("$._links.add-leetcode-username").doesNotExist());
    }

    @Test
    void linkingALeetCodeUsernameUpdatesTheProfile() throws Exception {
        String token = registerAndGetToken("victor", "victor@example.com", null);

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LinkLeetCodeUsernameRequest("real-victor-on-leetcode"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("real-victor-on-leetcode"))
                .andExpect(jsonPath("$._links.update-leetcode-username.href").exists());
    }

    @Test
    void linkingABlankLeetCodeUsernameIsABadRequest() throws Exception {
        String token = registerAndGetToken("wendy", "wendy@example.com", null);

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LinkLeetCodeUsernameRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void myProfileRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void myLeetCodeProgressUsesTheLinkedUsernameAndLinksBackToThePublicRoute() throws Exception {
        String token = registerAndGetToken("bianca", "bianca@example.com", "real-bianca-on-leetcode");
        when(leetCodeClient.fetchSolvedCounts("real-bianca-on-leetcode")).thenReturn(List.of(
                new LeetCodeDifficultyCount("All", 10),
                new LeetCodeDifficultyCount("Easy", 10)));

        mockMvc.perform(get("/api/me/leetcode-progress").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("real-bianca-on-leetcode"))
                .andExpect(jsonPath("$.easySolved").value(10))
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.public-progress.href").value(
                        org.hamcrest.Matchers.endsWith("/api/leetcode/users/real-bianca-on-leetcode/progress")));
    }

    @Test
    void myLeetCodeProgressIsAConflictWithoutALinkedUsernameRatherThanANotFound() throws Exception {
        String token = registerAndGetToken("carlos", "carlos@example.com", null);

        mockMvc.perform(get("/api/me/leetcode-progress").header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void linkingWithAMalformedJsonBodyIsABadRequest() throws Exception {
        String token = registerAndGetToken("dmitri", "dmitri@example.com", null);

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-valid-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void linkingWithAnUnsupportedContentTypeIsAnUnsupportedMediaType() throws Exception {
        String token = registerAndGetToken("elena", "elena@example.com", null);

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("real-elena-on-leetcode"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void aDisallowedHttpMethodOnMeIsAMethodNotAllowed() throws Exception {
        String token = registerAndGetToken("felix", "felix@example.com", null);

        mockMvc.perform(delete("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void linkingALeetCodeUsernameAlreadyLinkedToAnotherAccountIsAConflict() throws Exception {
        registerAndGetToken("gabriel-owner", "gabriel-owner@example.com", "shared-leetcode-handle");
        String otherToken = registerAndGetToken("helga", "helga@example.com", null);

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LinkLeetCodeUsernameRequest("shared-leetcode-handle"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("shared-leetcode-handle")));
    }

    @Test
    void relinkingTheSameLeetCodeUsernameToTheSameAccountStillSucceeds() throws Exception {
        String token = registerAndGetToken("ignatius", "ignatius@example.com", "real-ignatius-on-leetcode");

        mockMvc.perform(patch("/api/me/leetcode-username")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LinkLeetCodeUsernameRequest("real-ignatius-on-leetcode"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leetcodeUsername").value("real-ignatius-on-leetcode"));
    }
}
