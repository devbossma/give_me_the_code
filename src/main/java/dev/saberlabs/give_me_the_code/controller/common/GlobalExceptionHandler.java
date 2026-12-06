package dev.saberlabs.give_me_the_code.controller.common;

import dev.saberlabs.give_me_the_code.service.EmailAlreadyTakenException;
import dev.saberlabs.give_me_the_code.service.LeetCodeUsernameAlreadyLinkedException;
import dev.saberlabs.give_me_the_code.service.LeetCodeUsernameNotLinkedException;
import dev.saberlabs.give_me_the_code.service.ResourceNotFoundException;
import dev.saberlabs.give_me_the_code.service.UsernameAlreadyTakenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * One place for every controller's exceptions to turn into a consistent {@code application/
 * problem+json} body (RFC 7807, via Spring's own {@link ProblemDetail}, in place of a hand-rolled
 * error shape). Every entry here was provoked for real (bad enum query params, bad path variable
 * types, malformed JSON bodies, wrong HTTP method, wrong content type, a missing resource, a
 * missing precondition) and confirmed to produce the right status, not assumed from the
 * exception's name.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({UsernameAlreadyTakenException.class, EmailAlreadyTakenException.class,
            LeetCodeUsernameAlreadyLinkedException.class})
    public ResponseEntity<ProblemDetail> handleConflict(RuntimeException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    /** The caller's profile exists; it just can't satisfy this request until an account is linked. */
    @ExceptionHandler(LeetCodeUsernameNotLinkedException.class)
    public ResponseEntity<ProblemDetail> handleMissingPrecondition(LeetCodeUsernameNotLinkedException ex,
                                                                      HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler({BadCredentialsException.class, UsernameNotFoundException.class})
    public ResponseEntity<ProblemDetail> handleBadCredentials(RuntimeException ex, HttpServletRequest request) {
        // Deliberately the same message for "no such user" and "wrong password": distinguishing
        // them would let a caller enumerate valid usernames.
        return problem(HttpStatus.UNAUTHORIZED, "Invalid username or password", request);
    }

    /** Spring Security's own authorization failure; not reachable today (every user shares one role), kept for when it is. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "Access denied", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, message, request);
    }

    /** {@code @Validated} method-parameter constraints (query params/path variables), unlike body validation above. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex,
                                                                      HttpServletRequest request) {
        String message = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, message, request);
    }

    /** A path variable or query param that doesn't convert to the type the handler declared, e.g. {@code ?difficulty=NOPE}. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        String expected = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "a different type";
        String message = ex.getName() + ": '" + ex.getValue() + "' is not a valid " + expected;
        return problem(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> handleMissingParameter(MissingServletRequestParameterException ex,
                                                                   HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Missing required parameter: " + ex.getParameterName(), request);
    }

    /** A request body that isn't parseable JSON at all. Never echoes the parser's own message back. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleMalformedBody(HttpMessageNotReadableException ex,
                                                                HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Malformed JSON request body", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                    HttpServletRequest request) {
        return problem(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed: " + ex.getMethod(), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
                                                                       HttpServletRequest request) {
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported content type", request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleResourceNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /** Spring's own "no mapping found for this URL" exception: a genuine 404, not a server error. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "No such endpoint", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong", request);
    }

    /**
     * {@code title} and {@code status} come from the {@link HttpStatus} itself; {@code instance}
     * is the request path (RFC 7807's own place for it, rather than a custom field); {@code
     * timestamp} is a custom extension member, which the spec explicitly allows for.
     */
    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail, HttpServletRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setInstance(URI.create(request.getRequestURI()));
        problemDetail.setProperty("timestamp", Instant.now());
        return ResponseEntity.status(status).body(problemDetail);
    }
}
