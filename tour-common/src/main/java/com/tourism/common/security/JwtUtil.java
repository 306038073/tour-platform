package com.tourism.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT 工具：签发 + 校验（网关验签、用户服务签用同一份代码，保证两边算法一致）。
 *
 * <p>token 里的声明（claims）：
 * <ul>
 *   <li>sub  = 用户 id（管理员时为管理员 id，用 typ 区分）</li>
 *   <li>role = USER / ADMIN</li>
 *   <li>typ  = user / admin（方便网关按类型分流）</li>
 *   <li>jti  = 唯一 id（以后做黑名单/注销用）</li>
 *   <li>exp  = 过期时间</li>
 * </ul>
 */
public final class JwtUtil {

    private JwtUtil() {
    }

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String TYPE_USER = "user";
    public static final String TYPE_ADMIN = "admin";

    private static SecretKey key(String secret) {
        // HS256 要求密钥 >= 256 bit(32 字节)，短了补齐到 32 字节
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, bytes.length);
            bytes = padded;
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /**
     * 签发 token。
     * @param secret  密钥（配置文件里的 tour.jwt.secret）
     * @param issuer  签发者
     * @param subject 用户/管理员 id
     * @param role    角色（USER / ADMIN）
     * @param type    user / admin
     * @param expireSeconds 有效秒数
     */
    public static String issue(String secret, String issuer, Long subject, String role, String type, long expireSeconds) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expireSeconds * 1000L);
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("typ", type);
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(subject))
                .id(UUID.randomUUID().toString().replace("-", ""))
                .claims(claims)
                .issuedAt(now)
                .expiration(exp)
                .signWith(key(secret))
                .compact();
    }

    /**
     * 校验并解析 token；无效（过期/篡改/格式错）会抛异常。
     */
    public static Claims parse(String secret, String issuer, String token) {
        return Jwts.parser()
                .verifyWith(key(secret))
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static long getExpireSeconds(JwtProperties props) {
        return props.getExpireSeconds();
    }
}
