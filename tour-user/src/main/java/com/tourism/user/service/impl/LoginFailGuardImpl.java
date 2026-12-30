package com.tourism.user.service.impl;

import com.tourism.user.service.LoginFailGuard;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis 实现：key = tour:login:fail:{account}，计数，超过阈值（5 次）后写 lock key（15 分钟）。
 * 阈值/时长可配置，见 application.yml 的 tour.login.*。
 */
@Service
public class LoginFailGuardImpl implements LoginFailGuard {

    private static final String FAIL_PREFIX = "tour:login:fail:";
    private static final String LOCK_PREFIX = "tour:login:lock:";

    /** 连续失败多少次锁定 */
    private static final int MAX_FAILS = 5;
    /** 失败计数窗口 / 锁定时间（秒） */
    private static final long WINDOW_SECONDS = 900;

    private final StringRedisTemplate redis;

    public LoginFailGuardImpl(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean recordFailure(String account) {
        String key = FAIL_PREFIX + account;
        Long n = redis.opsForValue().increment(key);
        if (n != null && n == 1L) {
            redis.expire(key, Duration.ofSeconds(WINDOW_SECONDS));
        }
        if (n != null && n >= MAX_FAILS) {
            redis.opsForValue().set(LOCK_PREFIX + account, "1", Duration.ofSeconds(WINDOW_SECONDS));
            return true;
        }
        return false;
    }

    @Override
    public boolean isLocked(String account) {
        return Boolean.TRUE.equals(redis.hasKey(LOCK_PREFIX + account));
    }

    @Override
    public void clear(String account) {
        redis.delete(FAIL_PREFIX + account);
        redis.delete(LOCK_PREFIX + account);
    }

    @Override
    public long lockRemainingSeconds(String account) {
        Long ttl = redis.getExpire(LOCK_PREFIX + account);
        return ttl == null || ttl < 0 ? 0 : ttl;
    }
}
