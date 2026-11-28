package dev.saberlabs.give_me_the_code.controller;

import tools.jackson.databind.ObjectMapper;
import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private String registerBody(String username, String email) throws Exception {
        return objectMapper.writeValueAsString(new RegisterRequest(username, "hunter2222", email, null));
    }

    @Test
    void registeringANewUserReturnsABearerToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("alice", "alice@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void registeringTheSameUsernameTwiceIsAConflict() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("bob", "bob@example.com")));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("bob", "someone-else@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username already taken: bob"));
    }

    @Test
    void registeringWithAnInvalidEmailIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("carol", "not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loggingInWithTheRightPasswordReturnsABearerToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("dave", "dave@example.com")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("dave", "hunter2222"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loggingInWithTheWrongPasswordIsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerBody("erin", "erin@example.com")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("erin", "wrong-password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anUnprotectedRequestWithNoTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/challenges/daily"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenPassesSecurityAndReachesMvcDispatch() throws Exception {
        String registerResponse = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("frank", "frank@example.com")))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readValue(registerResponse, AuthResponse.class).token();

        // No /api/challenges/** controller exists yet (that's the next piece), so a valid token
        // proves authentication succeeded by reaching MVC dispatch and getting a 404 there,
        // not a 401 from the security filter chain itself.
        mockMvc.perform(get("/api/challenges/daily").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void anInvalidTokenIsRejectedJustLikeNoTokenAtAll() throws Exception {
        mockMvc.perform(get("/api/challenges/daily").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }
}
