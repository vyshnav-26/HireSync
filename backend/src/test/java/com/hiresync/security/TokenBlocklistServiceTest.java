package com.hiresync.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlocklistServiceTest {

    @Mock
    private RedisOperations<String, String> redisOperations;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private TokenBlocklistServiceImpl tokenBlocklistService;

    @BeforeEach
    void setUp() {
        tokenBlocklistService = new TokenBlocklistServiceImpl(redisOperations);
    }

    @Test
    @DisplayName("blocklistToken should store key in Redis with remaining TTL")
    void blocklistToken_ShouldStoreWithTtl() {
        when(redisOperations.opsForValue()).thenReturn(valueOperations);

        String token = "sample-jwt-token";
        long ttlMillis = 50000L;

        tokenBlocklistService.blocklistToken(token, ttlMillis);

        verify(valueOperations).set("auth:blocklist:" + token, "revoked", ttlMillis, TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("blocklistToken with Duration should store key in Redis with Duration TTL")
    void blocklistToken_WithDuration_ShouldStoreWithTtl() {
        when(redisOperations.opsForValue()).thenReturn(valueOperations);

        String token = "sample-jwt-token-duration";
        Duration duration = Duration.ofMinutes(15);

        tokenBlocklistService.blocklistToken(token, duration);

        verify(valueOperations).set("auth:blocklist:" + token, "revoked", duration.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Test
    @DisplayName("blocklistToken should ignore null or blank token or non-positive TTL")
    void blocklistToken_WhenInvalid_ShouldNotInteractWithRedis() {
        tokenBlocklistService.blocklistToken(null, 1000L);
        tokenBlocklistService.blocklistToken("", 1000L);
        tokenBlocklistService.blocklistToken("   ", 1000L);
        tokenBlocklistService.blocklistToken("valid-token", 0L);
        tokenBlocklistService.blocklistToken("valid-token", -100L);

        verify(redisOperations, never()).opsForValue();
    }

    @Test
    @DisplayName("isTokenBlocklisted should return true if key exists in Redis")
    void isTokenBlocklisted_WhenKeyExists_ShouldReturnTrue() {
        String token = "revoked-token";
        when(redisOperations.hasKey("auth:blocklist:" + token)).thenReturn(true);

        boolean result = tokenBlocklistService.isTokenBlocklisted(token);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("isTokenBlocklisted should return false if key does not exist in Redis")
    void isTokenBlocklisted_WhenKeyDoesNotExist_ShouldReturnFalse() {
        String token = "active-token";
        when(redisOperations.hasKey("auth:blocklist:" + token)).thenReturn(false);

        boolean result = tokenBlocklistService.isTokenBlocklisted(token);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("isTokenBlocklisted should return false for null or blank token without querying Redis")
    void isTokenBlocklisted_WhenNullOrBlank_ShouldReturnFalse() {
        assertThat(tokenBlocklistService.isTokenBlocklisted(null)).isFalse();
        assertThat(tokenBlocklistService.isTokenBlocklisted("")).isFalse();
        assertThat(tokenBlocklistService.isTokenBlocklisted("   ")).isFalse();

        verify(redisOperations, never()).hasKey(anyString());
    }
}
