package com.hiresync.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class TokenBlocklistServiceImpl implements TokenBlocklistService {

    public static final String BLOCKLIST_KEY_PREFIX = "auth:blocklist:";

    private final RedisOperations<String, String> redisTemplate;

    @Autowired
    public TokenBlocklistServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    TokenBlocklistServiceImpl(RedisOperations<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void blocklistToken(String token, long ttlMillis) {
        if (token == null || token.isBlank() || ttlMillis <= 0) {
            return;
        }
        String key = BLOCKLIST_KEY_PREFIX + token;
        redisTemplate.opsForValue().set(key, "revoked", ttlMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public boolean isTokenBlocklisted(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String key = BLOCKLIST_KEY_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}
