package com.tourism.user.service;

/**
 * 登出 / 改密后的 token 黑名单（jti 维度，存 Redis，TTL=token 剩余有效期）。
 * 抽象成接口：以后从 Redis 换实现只改一处（ADR-006）。
 */
public interface TokenBlacklistService {

    /** 把某个 jti 拉黑（直到它自然过期） */
    void blacklist(String jti, long ttlSeconds);

    /** 是否已被拉黑 */
    boolean isBlacklisted(String jti);
}
