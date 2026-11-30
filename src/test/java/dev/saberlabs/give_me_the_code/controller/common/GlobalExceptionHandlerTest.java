package dev.saberlabs.give_me_the_code.controller.common;

import dev.saberlabs.give_me_the_code.service.EmailAlreadyTakenException;
import dev.saberlabs.give_me_the_code.service.UsernameAlreadyTakenException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final HttpServletRequest request = mock(HttpServletRequest.class);

    {
        when(request.getRequestURI()).thenReturn("/api/auth/register");
    }

    @Test
    void usernameTakenBecomesAConflict() {
        ResponseEntity<ApiError> response = handler.handleConflict(
                new UsernameAlreadyTakenException("alice"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).contains("alice");
        assertThat(response.getBody().path()).isEqualTo("/api/auth/register");
    }

    @Test
    void emailTakenBecomesAConflict() {
        ResponseEntity<ApiError> response = handler.handleConflict(
                new EmailAlreadyTakenException("a@b.com"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void badCredentialsAndUnknownUsernameBothBecomeTheSameGenericUnauthorizedMessage() {
        ResponseEntity<ApiError> fromBadCredentials =
                handler.handleBadCredentials(new BadCredentialsException("bad"), request);
        ResponseEntity<ApiError> fromUnknownUser =
                handler.handleBadCredentials(new UsernameNotFoundException("no such user"), request);

        assertThat(fromBadCredentials.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(fromUnknownUser.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(fromBadCredentials.getBody().message()).isEqualTo(fromUnknownUser.getBody().message());
    }

    @Test
    void anUnmappedUrlIsANotFoundRatherThanASeverError() {
        ResponseEntity<ApiError> response = handler.handleNoResourceFound(
                new NoResourceFoundException(HttpMethod.GET, "/api/whatever", "no handler"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void anUnexpectedExceptionBecomesAGenericFiveHundredWithNoLeakedDetail() {
        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new RuntimeException("some internal secret detail"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).doesNotContain("internal secret detail");
    }
}
