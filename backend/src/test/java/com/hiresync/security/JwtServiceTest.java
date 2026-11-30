package com.hiresync.security;

import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final long ACCESS_EXPIRATION_MS = 3600000; // 1 hour
    private static final long REFRESH_EXPIRATION_MS = 86400000; // 24 hours

    private JwtServiceImpl jwtService;
    private User testUser;
    private UUID userId;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl(TEST_SECRET, ACCESS_EXPIRATION_MS, REFRESH_EXPIRATION_MS);
        userId = UUID.randomUUID();
        testUser = new User(
                userId,
                "john.doe@example.com",
                "$2a$10$hashedpassword",
                "John",
                "Doe",
                Role.CANDIDATE,
                Instant.now(),
                Instant.now()
        );
    }

    @Test
    @DisplayName("Should generate valid access token containing correct claims")
    void generateAccessToken_ShouldContainValidClaims() {
        String token = jwtService.generateAccessToken(testUser);

        assertThat(token).isNotBlank();
        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(userId);
        assertThat(jwtService.extractEmail(token)).isEqualTo("john.doe@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo(Role.CANDIDATE);
        assertThat(jwtService.extractExpiration(token)).isAfter(new Date());
    }

    @Test
    @DisplayName("Should generate valid refresh token containing correct subject and email")
    void generateRefreshToken_ShouldContainValidSubject() {
        String token = jwtService.generateRefreshToken(testUser);

        assertThat(token).isNotBlank();
        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(userId);
        assertThat(jwtService.extractEmail(token)).isEqualTo("john.doe@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo(Role.CANDIDATE);
    }

    @Test
    @DisplayName("validateToken should return false for tampered token")
    void validateToken_WhenTampered_ShouldReturnFalse() {
        String token = jwtService.generateAccessToken(testUser);
        String tamperedToken = token.substring(0, token.length() - 5) + "abcde";

        assertThat(jwtService.validateToken(tamperedToken)).isFalse();
    }

    @Test
    @DisplayName("validateToken should return false for malformed or null token")
    void validateToken_WhenMalformedOrNull_ShouldReturnFalse() {
        assertThat(jwtService.validateToken("not-a-valid-jwt")).isFalse();
        assertThat(jwtService.validateToken("")).isFalse();
        assertThat(jwtService.validateToken(null)).isFalse();
    }

    @Test
    @DisplayName("validateToken should return false for expired token")
    void validateToken_WhenExpired_ShouldReturnFalse() {
        JwtServiceImpl expiredJwtService = new JwtServiceImpl(TEST_SECRET, -1000, -1000);
        String expiredToken = expiredJwtService.generateAccessToken(testUser);

        assertThat(expiredJwtService.validateToken(expiredToken)).isFalse();
    }

    @Test
    @DisplayName("Should return configured expiration milliseconds")
    void getExpirationMs_ShouldReturnConfiguredValues() {
        assertThat(jwtService.getAccessTokenExpirationMs()).isEqualTo(ACCESS_EXPIRATION_MS);
        assertThat(jwtService.getRefreshTokenExpirationMs()).isEqualTo(REFRESH_EXPIRATION_MS);
    }
}
