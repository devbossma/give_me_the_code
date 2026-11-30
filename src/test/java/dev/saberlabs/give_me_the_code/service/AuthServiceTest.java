package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.controller.auth.AuthResponse;
import dev.saberlabs.give_me_the_code.controller.auth.LoginRequest;
import dev.saberlabs.give_me_the_code.controller.auth.RegisterRequest;
import dev.saberlabs.give_me_the_code.model.User;
import dev.saberlabs.give_me_the_code.repository.UserRepository;
import dev.saberlabs.give_me_the_code.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    private AuthService authService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService, authenticationManager);
    }

    @Test
    void registerHashesThePasswordAndReturnsABearerToken() {
        RegisterRequest request = new RegisterRequest("alice", "hunter22", "alice@example.com", null);
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("hunter22")).thenReturn("hashed-password");
        when(jwtService.generateToken("alice")).thenReturn("a-jwt-token");

        AuthResponse response = authService.register(request);

        assertThat(response).isEqualTo(new AuthResponse("a-jwt-token", "Bearer"));
        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getPassword()).isEqualTo("hashed-password");
        assertThat(savedUser.getValue().getUsername()).isEqualTo("alice");
    }

    @Test
    void registerRejectsAnAlreadyTakenUsername() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "hunter22", "a@b.com", null)))
                .isInstanceOf(UsernameAlreadyTakenException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsAnAlreadyTakenEmail() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("a@b.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("alice", "hunter22", "a@b.com", null)))
                .isInstanceOf(EmailAlreadyTakenException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsABearerTokenOnValidCredentials() {
        when(jwtService.generateToken("alice")).thenReturn("a-jwt-token");

        AuthResponse response = authService.login(new LoginRequest("alice", "hunter22"));

        assertThat(response).isEqualTo(new AuthResponse("a-jwt-token", "Bearer"));
    }

    @Test
    void loginPropagatesBadCredentialsWithoutIssuingAToken() {
        doThrow(new BadCredentialsException("bad")).when(authenticationManager).authenticate(any());

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verify(jwtService, never()).generateToken(any());
    }
}
