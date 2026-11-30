package com.hiresync.service;

import com.hiresync.exception.ApiException;
import com.hiresync.model.dto.AuthResponse;
import com.hiresync.model.dto.LoginRequest;
import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;
import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import com.hiresync.repository.UserRepository;
import com.hiresync.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest validRequest;
    private LoginRequest validLoginRequest;
    private User existingUser;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        validRequest = new RegisterRequest(
                "candidate@example.com",
                "SecurePass123!",
                "John",
                "Doe"
        );
        validLoginRequest = new LoginRequest(
                "candidate@example.com",
                "SecurePass123!"
        );
        existingUser = new User(
                userId,
                "candidate@example.com",
                "$2a$10$encodedPasswordHash",
                "John",
                "Doe",
                Role.CANDIDATE,
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    @DisplayName("Should successfully register candidate with hashed password and Role.CANDIDATE")
    void register_WhenValidRequest_ShouldCreateCandidateUser() {
        when(userRepository.existsByEmail("candidate@example.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass123!")).thenReturn("$2a$10$encodedPasswordHash");

        UUID generatedId = UUID.randomUUID();
        Instant now = Instant.now();
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User userToSave = invocation.getArgument(0);
            return new User(
                    generatedId,
                    userToSave.getEmail(),
                    userToSave.getPasswordHash(),
                    userToSave.getFirstName(),
                    userToSave.getLastName(),
                    userToSave.getRole(),
                    now,
                    now
            );
        });

        UserSummaryResponse response = authService.register(validRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(generatedId);
        assertThat(response.getEmail()).isEqualTo("candidate@example.com");
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Doe");
        assertThat(response.getRole()).isEqualTo(Role.CANDIDATE);
        assertThat(response.getCreatedAt()).isEqualTo(now);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("candidate@example.com");
        assertThat(savedUser.getPasswordHash()).isEqualTo("$2a$10$encodedPasswordHash");
        assertThat(savedUser.getRole()).isEqualTo(Role.CANDIDATE);
    }

    @Test
    @DisplayName("Should normalize email by trimming and converting to lowercase")
    void register_ShouldNormalizeEmail() {
        RegisterRequest requestWithWhitespace = new RegisterRequest(
                "  Candidate.User@Example.COM  ",
                "SecurePass123!",
                " John ",
                " Doe "
        );

        when(userRepository.existsByEmail("candidate.user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("SecurePass123!")).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register(requestWithWhitespace);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("candidate.user@example.com");
        assertThat(savedUser.getFirstName()).isEqualTo("John");
        assertThat(savedUser.getLastName()).isEqualTo("Doe");
    }

    @Test
    @DisplayName("Should throw ApiException with HTTP 409 Conflict when email is already registered")
    void register_WhenEmailAlreadyExists_ShouldThrowConflictException() {
        when(userRepository.existsByEmail("candidate@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(validRequest))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiEx.getMessage()).contains("already exists");
                });

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should successfully authenticate user with valid credentials and return tokens")
    void login_WhenValidCredentials_ShouldReturnAuthResponse() {
        when(userRepository.findByEmail("candidate@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("SecurePass123!", existingUser.getPasswordHash())).thenReturn(true);
        when(jwtService.generateAccessToken(existingUser)).thenReturn("mocked.access.jwt");
        when(jwtService.generateRefreshToken(existingUser)).thenReturn("mocked.refresh.jwt");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(validLoginRequest);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mocked.access.jwt");
        assertThat(response.getToken()).isEqualTo("mocked.access.jwt");
        assertThat(response.getRefreshToken()).isEqualTo("mocked.refresh.jwt");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(86400L);
        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().getId()).isEqualTo(userId);
        assertThat(response.getUser().getEmail()).isEqualTo("candidate@example.com");
        assertThat(response.getUser().getRole()).isEqualTo(Role.CANDIDATE);
    }

    @Test
    @DisplayName("Should normalize email during login by trimming and lowercasing")
    void login_ShouldNormalizeEmail() {
        LoginRequest whitespaceRequest = new LoginRequest("  Candidate@Example.COM  ", "SecurePass123!");
        when(userRepository.findByEmail("candidate@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("SecurePass123!", existingUser.getPasswordHash())).thenReturn(true);
        when(jwtService.generateAccessToken(existingUser)).thenReturn("mocked.access.jwt");
        when(jwtService.generateRefreshToken(existingUser)).thenReturn("mocked.refresh.jwt");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(whitespaceRequest);

        assertThat(response).isNotNull();
        verify(userRepository).findByEmail("candidate@example.com");
    }

    @Test
    @DisplayName("Should throw ApiException 401 Unauthorized when user email does not exist")
    void login_WhenUserNotFound_ShouldThrowUnauthorized() {
        when(userRepository.findByEmail("candidate@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(validLoginRequest))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiEx.getMessage()).isEqualTo("Invalid email or password");
                });

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateAccessToken(any(User.class));
    }

    @Test
    @DisplayName("Should throw ApiException 401 Unauthorized when password does not match")
    void login_WhenPasswordIncorrect_ShouldThrowUnauthorized() {
        when(userRepository.findByEmail("candidate@example.com")).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("SecurePass123!", existingUser.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(validLoginRequest))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiEx.getMessage()).isEqualTo("Invalid email or password");
                });

        verify(jwtService, never()).generateAccessToken(any(User.class));
    }
}
