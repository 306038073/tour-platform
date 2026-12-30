package com.tourism.user.service.impl;

import com.tourism.user.service.TokenBlacklistService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/** Redis 实现：key = tour:jwt:black:{jti}，值 1。 */
@Service
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    private static final String PREFIX = "tour:jwt:black:";

    private final StringRedisTemplate redis;

    public TokenBlacklistServiceImpl(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void blacklist(String jti, long ttlSeconds) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        long ttl = Math.max(ttlSeconds, 1);
        redis.opsForValue().set(PREFIX + jti, "1", Duration.ofSeconds(ttl));
    }

    @Override
    public boolean isBlacklisted(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        Boolean hit = redis.hasKey(PREFIX + jti);
        return Boolean.TRUE.equals(hit);
    }
}
