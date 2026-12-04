package dev.saberlabs.give_me_the_code.controller.common;

import dev.saberlabs.give_me_the_code.service.EmailAlreadyTakenException;
import dev.saberlabs.give_me_the_code.service.LeetCodeUsernameNotLinkedException;
import dev.saberlabs.give_me_the_code.service.ResourceNotFoundException;
import dev.saberlabs.give_me_the_code.service.UsernameAlreadyTakenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Set;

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
    void aMissingLeetCodeLinkBecomesAConflictRatherThanANotFound() {
        ResponseEntity<ApiError> response = handler.handleMissingPrecondition(
                new LeetCodeUsernameNotLinkedException("No LeetCode username linked yet"), request);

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
    void accessDeniedBecomesAForbidden() {
        ResponseEntity<ApiError> response = handler.handleAccessDenied(
                new AccessDeniedException("denied"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void aConstraintViolationBecomesABadRequest() {
        ResponseEntity<ApiError> response = handler.handleConstraintViolation(
                new ConstraintViolationException("ignored", Set.of()), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void aTypeMismatchedQueryParamBecomesABadRequestNamingTheOffendingParam() {
        MethodParameter parameter = mock(MethodParameter.class);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "NOT_A_DIFFICULTY", null, "difficulty", parameter, new IllegalArgumentException());

        ResponseEntity<ApiError> response = handler.handleTypeMismatch(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).contains("difficulty").contains("NOT_A_DIFFICULTY");
    }

    @Test
    void aMissingRequiredParameterBecomesABadRequestNamingIt() {
        ResponseEntity<ApiError> response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("username", "String"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).contains("username");
    }

    @Test
    void malformedJsonBecomesABadRequestWithoutLeakingTheParserMessage() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "Jackson internals: line 1 column 2", mock(HttpInputMessage.class));

        ResponseEntity<ApiError> response = handler.handleMalformedBody(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).doesNotContain("Jackson internals");
    }

    @Test
    void aDisallowedHttpMethodBecomesAMethodNotAllowed() {
        ResponseEntity<ApiError> response = handler.handleMethodNotAllowed(
                new HttpRequestMethodNotSupportedException("DELETE", List.of("GET", "POST")), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    void anUnsupportedContentTypeBecomesAnUnsupportedMediaType() {
        ResponseEntity<ApiError> response = handler.handleUnsupportedMediaType(
                new HttpMediaTypeNotSupportedException(MediaType.TEXT_PLAIN, List.of(MediaType.APPLICATION_JSON)),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void aMissingResourceBecomesANotFound() {
        ResponseEntity<ApiError> response = handler.handleResourceNotFound(
                new ResourceNotFoundException("No such challenge: 999"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().message()).contains("999");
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
