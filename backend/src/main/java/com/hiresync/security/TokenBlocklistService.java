package com.hiresync.security;

import java.time.Duration;

/**
 * Service managing token revocation and invalidation state in Redis cache.
 */
public interface TokenBlocklistService {

    /**
     * Adds a token to the revocation blocklist with a remaining TTL.
     *
     * @param token the JWT token string
     * @param ttlMillis time-to-live in milliseconds
     */
    void blocklistToken(String token, long ttlMillis);

    /**
     * Adds a token to the revocation blocklist with a duration TTL.
     *
     * @param token the JWT token string
     * @param duration time-to-live duration
     */
    default void blocklistToken(String token, Duration duration) {
        if (duration != null) {
            blocklistToken(token, duration.toMillis());
        }
    }

    /**
     * Checks if the given token is present in the blocklist.
     *
     * @param token the JWT token string
     * @return true if blocklisted, false otherwise
     */
    boolean isTokenBlocklisted(String token);
}
