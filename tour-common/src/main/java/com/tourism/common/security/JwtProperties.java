package com.tourism.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置（网关和用户服务必须用同一份 secret / issuer，否则验签不过）。
 * 本地开发默认值写在 application.yml，部署时用环境变量 TOUR_JWT_SECRET 覆盖。
 */
@ConfigurationProperties(prefix = "tour.jwt")
public class JwtProperties {

    /** 签名密钥（HS256 至少 32 字节，生产用环境变量注入） */
    private String secret = "tour-platform-dev-secret-change-me-2026-please";
    /** 签发者 */
    private String issuer = "tour-platform";
    /** token 有效期（秒），默认 7 天 */
    private long expireSeconds = 7 * 24 * 3600L;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    public void setExpireSeconds(long expireSeconds) {
        this.expireSeconds = expireSeconds;
    }
}
