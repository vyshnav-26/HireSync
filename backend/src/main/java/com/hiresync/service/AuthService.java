package com.hiresync.service;

import com.hiresync.model.dto.AuthResponse;
import com.hiresync.model.dto.LoginRequest;
import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;

/**
 * Service interface handling authentication and registration operations.
 */
public interface AuthService {

    /**
     * Registers a new candidate user.
     *
     * @param request the registration request containing credentials and user details
     * @return summary response of the registered user
     * @throws com.hiresync.exception.ApiException with HttpStatus.CONFLICT if email already exists
     */
    UserSummaryResponse register(RegisterRequest request);

    /**
     * Authenticates a user with email and password credentials.
     *
     * @param request the login credentials
     * @return authentication response containing tokens and user details
     * @throws com.hiresync.exception.ApiException with HttpStatus.UNAUTHORIZED if credentials are invalid
     */
    AuthResponse login(LoginRequest request);

    /**
     * Refreshes an authenticated session by rotating the refresh token and generating a new access token.
     *
     * @param request the refresh token request
     * @return authentication response containing new tokens and user details
     * @throws com.hiresync.exception.ApiException with HttpStatus.UNAUTHORIZED if token is invalid, expired, revoked, or user not found
     */
    AuthResponse refreshToken(com.hiresync.model.dto.RefreshTokenRequest request);

    /**
     * Logs out a user by invalidating the current access token and/or refresh token.
     *
     * @param authHeader the Authorization header value containing Bearer access token (optional)
     * @param request the logout request containing refresh token (optional)
     */
    void logout(String authHeader, com.hiresync.model.dto.LogoutRequest request);
}

