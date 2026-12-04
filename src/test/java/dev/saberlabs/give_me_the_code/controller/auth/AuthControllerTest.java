package dev.saberlabs.give_me_the_code.controller.auth;

import dev.saberlabs.give_me_the_code.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest extends AbstractIntegrationTest {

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
        mockMvc.perform(get("/api/this-path-does-not-exist"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aValidTokenPassesSecurityAndReachesMvcDispatch() throws Exception {
        String registerResponse = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("frank", "frank@example.com")))
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readValue(registerResponse, AuthResponse.class).token();

        // A deliberately nonexistent path, not a real business endpoint: a valid token proves
        // authentication succeeded by reaching MVC dispatch and getting a 404 there, not a 401
        // from the security filter chain itself. Using a real endpoint here would both couple
        // this auth test to whatever business routes happen to exist, and, worse, actually call
        // out to LeetCode if that route were /api/challenges/daily.
        mockMvc.perform(get("/api/this-path-does-not-exist").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void anInvalidTokenIsRejectedJustLikeNoTokenAtAll() throws Exception {
        mockMvc.perform(get("/api/this-path-does-not-exist").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registeringWithAMalformedJsonBodyIsABadRequestNotAServerError() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-valid-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registeringWithAnUnsupportedContentTypeIsAnUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("username=gina"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void aDisallowedHttpMethodOnRegisterIsAMethodNotAllowed() throws Exception {
        mockMvc.perform(get("/api/auth/register"))
                .andExpect(status().isMethodNotAllowed());
    }
}
