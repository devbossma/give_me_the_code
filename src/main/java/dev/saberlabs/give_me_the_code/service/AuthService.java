package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.controller.auth.AuthResponse;
import dev.saberlabs.give_me_the_code.controller.auth.LoginRequest;
import dev.saberlabs.give_me_the_code.controller.auth.RegisterRequest;
import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import dev.saberlabs.give_me_the_code.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login: the only two ways to get a bearer token for this API. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                        AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    /**
     * @throws UsernameAlreadyTakenException if the username is already registered
     * @throws EmailAlreadyTakenException    if the email is already registered
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new UsernameAlreadyTakenException(request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyTakenException(request.email());
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()),
                request.email(), request.leetcodeUsername());
        userRepository.save(user);
        return AuthResponse.bearer(jwtService.generateToken(user.getUsername()));
    }

    /** Delegates the actual credential check to Spring Security; throws BadCredentialsException on failure. */
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        return AuthResponse.bearer(jwtService.generateToken(request.username()));
    }
}
