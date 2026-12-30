package com.tourism.ai.gate;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.ai.entity.AiSemanticCache;
import com.tourism.ai.mapper.AiSemanticCacheMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * AI 网关三件套之一：语义缓存。
 * 思路：不把原始问题当缓存键，而是把问题归一化成"意图键"（场景+城市+天数+人数+偏好排序+版本），
 * 同一意图（如"南昌 2 天 亲子游"和"南昌 2天 亲子 规划"）得到同一个键 → 命中缓存，不重复调外部工具/AI。
 * 命中时 Redis 取结果；Redis 丢了还能从 MySQL 语义缓存表回填。
 */
@Component
public class SemanticCache {

    private static final Logger log = LoggerFactory.getLogger(SemanticCache.class);

    @Value("${ai.cache-ttl-seconds:1800}")
    private long ttlSeconds;

    /** 缓存版本：算法/模板升级时递增，旧缓存自动失效（也用于"版本失效评测"）。 */
    public static final String PROMPT_VERSION = "plan-v1";

    private final StringRedisTemplate redis;
    private final AiSemanticCacheMapper cacheMapper;

    public SemanticCache(StringRedisTemplate redis, AiSemanticCacheMapper cacheMapper) {
        this.redis = redis;
        this.cacheMapper = cacheMapper;
    }

    public static String normalize(String scene, String intentRaw) {
        String s = intentRaw == null ? "" : intentRaw.trim().toLowerCase();
        s = s.replaceAll("\\s+", "").replaceAll("[，。,.!?！？、]", "");
        return scene + "|" + PROMPT_VERSION + "|" + s;
    }

    public static String hash(String scene, String intentRaw) {
        String key = normalize(scene, intentRaw);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", dig[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(key.hashCode());
        }
    }

    public String get(String scene, String intent) {
        String h = hash(scene, intent);
        try {
            String v = redis.opsForValue().get("ai:semantic:" + h);
            if (v != null && !v.isBlank()) {
                touch(h);
                return v;
            }
        } catch (Exception e) {
            log.warn("语义缓存 Redis 读取失败: {}", e.getMessage());
        }
        // 回源 MySQL（Redis 清空后仍能命中）
        try {
            AiSemanticCache row = cacheMapper.selectOne(new LambdaQueryWrapper<AiSemanticCache>()
                    .eq(AiSemanticCache::getIntentHash, h).last("LIMIT 1"));
            if (row != null && row.getResultJson() != null) {
                redis.opsForValue().set("ai:semantic:" + h, row.getResultJson(), ttlSeconds, TimeUnit.SECONDS);
                touch(h);
                return row.getResultJson();
            }
        } catch (Exception e) {
            log.warn("语义缓存 DB 读取失败: {}", e.getMessage());
        }
        return null;
    }

    public void put(String scene, String intent, String json) {
        String h = hash(scene, intent);
        try {
            redis.opsForValue().set("ai:semantic:" + h, json, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("语义缓存 Redis 写入失败: {}", e.getMessage());
        }
        try {
            AiSemanticCache row = cacheMapper.selectOne(new LambdaQueryWrapper<AiSemanticCache>()
                    .eq(AiSemanticCache::getIntentHash, h).last("LIMIT 1"));
            if (row == null) {
                AiSemanticCache c = new AiSemanticCache();
                c.setScene(scene);
                c.setIntent(normalize(scene, intent));
                c.setIntentHash(h);
                c.setResultJson(json);
                c.setHitCount(0);
                c.setExpireAt(LocalDateTime.now().plusSeconds(ttlSeconds));
                cacheMapper.insert(c);
            } else {
                cacheMapper.update(null, new LambdaUpdateWrapper<AiSemanticCache>()
                        .eq(AiSemanticCache::getId, row.getId()).set(AiSemanticCache::getResultJson, json)
                        .set(AiSemanticCache::getExpireAt, LocalDateTime.now().plusSeconds(ttlSeconds)));
            }
        } catch (Exception e) {
            log.warn("语义缓存 DB 写入失败: {}", e.getMessage());
        }
    }

    private void touch(String h) {
        try {
            cacheMapper.update(null, new LambdaUpdateWrapper<AiSemanticCache>()
                    .eq(AiSemanticCache::getIntentHash, h).setSql("hit_count = hit_count + 1"));
        } catch (Exception ignore) {
            // ignore
        }
    }

    /** 管理员手动清空某场景缓存（如更新了数据/模板）。 */
    public int clear(String scene) {
        try {
            java.util.Set<String> keys = redis.keys("ai:semantic:*");
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception ignore) {
            // ignore
        }
        LambdaQueryWrapper<AiSemanticCache> q = new LambdaQueryWrapper<>();
        if (scene != null && !scene.isBlank()) {
            q.eq(AiSemanticCache::getScene, scene);
        }
        return cacheMapper.delete(q);
    }

    public long ttlSeconds() {
        return ttlSeconds;
    }
}
