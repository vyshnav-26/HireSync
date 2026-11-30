package com.hiresync.controller;

import com.hiresync.model.dto.ApiResponse;
import com.hiresync.model.dto.AuthResponse;
import com.hiresync.model.dto.LoginRequest;
import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;
import com.hiresync.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for authentication and user account lifecycle endpoints.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Registers a new candidate account.
     *
     * @param request candidate registration details
     * @return created candidate summary wrapped in standardized API response
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> register(@Valid @RequestBody RegisterRequest request) {
        UserSummaryResponse response = authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Candidate registered successfully"));
    }

    /**
     * Authenticates a user with email and password credentials.
     *
     * @param request user login credentials
     * @return authentication response containing tokens and user profile
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(response, "Login successful"));
    }
}
