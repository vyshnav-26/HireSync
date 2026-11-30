package com.hiresync.security;

import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import java.util.Date;
import java.util.UUID;

/**
 * Service handling JWT token generation, parsing, validation, and claim extraction.
 */
public interface JwtService {

    /**
     * Generates a signed JWT access token for the given user.
     *
     * @param user the authenticated user
     * @return signed JWT access token string
     */
    String generateAccessToken(User user);

    /**
     * Generates a signed JWT refresh token for the given user.
     *
     * @param user the authenticated user
     * @return signed JWT refresh token string
     */
    String generateRefreshToken(User user);

    /**
     * Validates whether a token is structurally valid, properly signed, and not expired.
     *
     * @param token the JWT string
     * @return true if valid, false otherwise
     */
    boolean validateToken(String token);

    /**
     * Extracts the user ID (subject claim) from the token.
     *
     * @param token the JWT string
     * @return user UUID
     */
    UUID extractUserId(String token);

    /**
     * Extracts the user email claim from the token.
     *
     * @param token the JWT string
     * @return user email
     */
    String extractEmail(String token);

    /**
     * Extracts the user role claim from the token.
     *
     * @param token the JWT string
     * @return user Role
     */
    Role extractRole(String token);

    /**
     * Extracts the token expiration date.
     *
     * @param token the JWT string
     * @return expiration Date
     */
    Date extractExpiration(String token);

    /**
     * Extracts the token type claim (e.g. ACCESS or REFRESH) from the token.
     *
     * @param token the JWT string
     * @return token type string
     */
    String extractTokenType(String token);

    /**
     * Returns the configured access token expiration time in milliseconds.
     *
     * @return expiration in ms
     */
    long getAccessTokenExpirationMs();

    /**
     * Returns the configured refresh token expiration time in milliseconds.
     *
     * @return expiration in ms
     */
    long getRefreshTokenExpirationMs();
}
