package com.hiresync.service;

import com.hiresync.exception.ApiException;
import com.hiresync.model.dto.AuthResponse;
import com.hiresync.model.dto.LoginRequest;
import com.hiresync.model.dto.LogoutRequest;
import com.hiresync.model.dto.RefreshTokenRequest;
import com.hiresync.model.dto.RegisterRequest;
import com.hiresync.model.dto.UserSummaryResponse;
import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import com.hiresync.repository.UserRepository;
import com.hiresync.security.JwtService;
import com.hiresync.security.JwtServiceImpl;
import com.hiresync.security.TokenBlocklistService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlocklistService tokenBlocklistService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenBlocklistService tokenBlocklistService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlocklistService = tokenBlocklistService;
    }

    @Override
    public UserSummaryResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        Role requestedRole = request.getRole() != null ? request.getRole() : Role.CANDIDATE;
        if (requestedRole == Role.ADMIN) {
            throw new ApiException("Admin self-registration is not allowed", HttpStatus.FORBIDDEN);
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException("An account with this email already exists", HttpStatus.CONFLICT);
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());

        User user = new User(
                normalizedEmail,
                hashedPassword,
                request.getFirstName().trim(),
                request.getLastName().trim(),
                requestedRole
        );

        User savedUser = userRepository.save(user);
        return UserSummaryResponse.fromEntity(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException("Invalid email or password", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException("Invalid email or password", HttpStatus.UNAUTHORIZED);
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        long expiresIn = jwtService.getAccessTokenExpirationMs() / 1000;

        UserSummaryResponse userSummary = UserSummaryResponse.fromEntity(user);
        return new AuthResponse(accessToken, refreshToken, expiresIn, userSummary);
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        if (token == null || !jwtService.validateToken(token)) {
            throw new ApiException("Invalid or expired refresh token", HttpStatus.UNAUTHORIZED);
        }

        String tokenType = jwtService.extractTokenType(token);
        if (!JwtServiceImpl.TOKEN_TYPE_REFRESH.equals(tokenType)) {
            throw new ApiException("Provided token is not a refresh token", HttpStatus.UNAUTHORIZED);
        }

        UUID userId = jwtService.extractUserId(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));

        // Revoke the old refresh token (token rotation)
        long remainingTtl = jwtService.extractExpiration(token).getTime() - System.currentTimeMillis();
        if (remainingTtl > 0) {
            tokenBlocklistService.blocklistToken(token, remainingTtl);
        }

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        long expiresIn = jwtService.getAccessTokenExpirationMs() / 1000;

        UserSummaryResponse userSummary = UserSummaryResponse.fromEntity(user);
        return new AuthResponse(newAccessToken, newRefreshToken, expiresIn, userSummary);
    }

    @Override
    public void logout(String authHeader, LogoutRequest request) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String accessToken = authHeader.substring(7).trim();
            if (jwtService.validateToken(accessToken)) {
                long remainingTtl = jwtService.extractExpiration(accessToken).getTime() - System.currentTimeMillis();
                if (remainingTtl > 0) {
                    tokenBlocklistService.blocklistToken(accessToken, remainingTtl);
                }
            }
        }

        if (request != null && request.getRefreshToken() != null && !request.getRefreshToken().isBlank()) {
            String refreshToken = request.getRefreshToken().trim();
            if (jwtService.validateToken(refreshToken)) {
                long remainingTtl = jwtService.extractExpiration(refreshToken).getTime() - System.currentTimeMillis();
                if (remainingTtl > 0) {
                    tokenBlocklistService.blocklistToken(refreshToken, remainingTtl);
                }
            }
        }
    }
}
