package com.hiresync.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hiresync.exception.ApiException;
import com.hiresync.exception.GlobalExceptionHandler;
import com.hiresync.model.dto.AuthResponse;
import com.hiresync.model.dto.LoginRequest;
import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;
import com.hiresync.model.enums.Role;
import com.hiresync.security.SecurityConfig;
import com.hiresync.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 201 Created and UserSummaryResponse on valid request")
    void register_WhenValidRequest_ShouldReturnCreated() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "candidate@example.com",
                "Password123!",
                "Alice",
                "Wonderland"
        );

        UUID userId = UUID.randomUUID();
        UserSummaryResponse response = new UserSummaryResponse(
                userId,
                "candidate@example.com",
                "Alice",
                "Wonderland",
                Role.CANDIDATE,
                Instant.now()
        );

        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", containsString("Candidate registered successfully")))
                .andExpect(jsonPath("$.data.id", is(userId.toString())))
                .andExpect(jsonPath("$.data.email", is("candidate@example.com")))
                .andExpect(jsonPath("$.data.firstName", is("Alice")))
                .andExpect(jsonPath("$.data.lastName", is("Wonderland")))
                .andExpect(jsonPath("$.data.role", is("CANDIDATE")))
                .andExpect(jsonPath("$.data.createdAt", notNullValue()))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 409 Conflict when email already exists")
    void register_WhenDuplicateEmail_ShouldReturnConflict() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "existing@example.com",
                "Password123!",
                "Alice",
                "Wonderland"
        );

        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ApiException("An account with this email already exists", HttpStatus.CONFLICT));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("An account with this email already exists")))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 400 Bad Request with field errors when request body is empty")
    void register_WhenEmptyBody_ShouldReturnBadRequest() throws Exception {
        RegisterRequest emptyRequest = new RegisterRequest();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.data.email", notNullValue()))
                .andExpect(jsonPath("$.data.password", notNullValue()))
                .andExpect(jsonPath("$.data.firstName", notNullValue()))
                .andExpect(jsonPath("$.data.lastName", notNullValue()));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 400 Bad Request when email format is invalid")
    void register_WhenInvalidEmailFormat_ShouldReturnBadRequest() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "not-a-valid-email",
                "Password123!",
                "Alice",
                "Wonderland"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.data.email", notNullValue()));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 400 Bad Request when password is shorter than 8 characters")
    void register_WhenPasswordTooShort_ShouldReturnBadRequest() throws Exception {
        RegisterRequest request = new RegisterRequest(
                "valid@example.com",
                "short",
                "Alice",
                "Wonderland"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.data.password", containsString("at least 8 characters")));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - Should return 200 OK and AuthResponse on valid credentials")
    void login_WhenValidCredentials_ShouldReturnOkWithTokens() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "Password123!");

        UUID userId = UUID.randomUUID();
        UserSummaryResponse userSummary = new UserSummaryResponse(
                userId,
                "user@example.com",
                "Alice",
                "Wonderland",
                Role.CANDIDATE,
                Instant.now()
        );

        AuthResponse authResponse = new AuthResponse(
                "mock.access.token",
                "mock.refresh.token",
                "Bearer",
                86400L,
                userSummary
        );

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Login successful")))
                .andExpect(jsonPath("$.data.accessToken", is("mock.access.token")))
                .andExpect(jsonPath("$.data.token", is("mock.access.token")))
                .andExpect(jsonPath("$.data.refreshToken", is("mock.refresh.token")))
                .andExpect(jsonPath("$.data.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.data.expiresIn", is(86400)))
                .andExpect(jsonPath("$.data.user.id", is(userId.toString())))
                .andExpect(jsonPath("$.data.user.email", is("user@example.com")))
                .andExpect(jsonPath("$.data.user.role", is("CANDIDATE")));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - Should return 401 Unauthorized when credentials are invalid")
    void login_WhenInvalidCredentials_ShouldReturnUnauthorized() throws Exception {
        LoginRequest request = new LoginRequest("user@example.com", "WrongPassword!");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ApiException("Invalid email or password", HttpStatus.UNAUTHORIZED));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Invalid email or password")))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - Should return 400 Bad Request when request body has blank fields")
    void login_WhenBlankFields_ShouldReturnBadRequest() throws Exception {
        LoginRequest emptyRequest = new LoginRequest("", "");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.data.email", notNullValue()))
                .andExpect(jsonPath("$.data.password", notNullValue()));

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - Should return 400 Bad Request when email format is invalid")
    void login_WhenInvalidEmailFormat_ShouldReturnBadRequest() throws Exception {
        LoginRequest request = new LoginRequest("not-an-email", "Password123!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.data.email", notNullValue()));

        verify(authService, never()).login(any());
    }
}
