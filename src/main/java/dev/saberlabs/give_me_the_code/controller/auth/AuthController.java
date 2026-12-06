package dev.saberlabs.give_me_the_code.controller.auth;

import dev.saberlabs.give_me_the_code.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Issues the bearer tokens every other endpoint in this API requires. */
@Tag(name = "Auth", description = "Register and log in; the only endpoints that don't need a bearer token")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * @param request username/password/email, plus an optional leetcodeUsername (can be linked
     *                 later instead via {@code PATCH /api/me/leetcode-username})
     * @return 201 with a bearer token for the new account
     * @throws dev.saberlabs.give_me_the_code.service.UsernameAlreadyTakenException 409 if the username is taken
     * @throws dev.saberlabs.give_me_the_code.service.EmailAlreadyTakenException 409 if the email is taken
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /**
     * @param request username/password of an already-registered account
     * @return 200 with a fresh bearer token
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
