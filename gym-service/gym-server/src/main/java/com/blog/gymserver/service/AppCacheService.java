package com.blog.gymserver.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppCacheService {

    // 页面数据缓存 30 分钟，到期 Redis 自动清理
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public <T> T get(String key, TypeReference<T> type) {
        String json = redisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("读取缓存失败,清除脏缓存:key={}", key, e);
            redisTemplate.delete(key);
            return null;
        }
    }

    public void put(String key, Object value) {
        put(key, value, CACHE_TTL);
    }

    /**
     * 自定义过期时间的写入，按会员维度、时效性较强的数据用更短的 TTL
     */
    public void put(String key, Object value, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, json, ttl);
        } catch (Exception e) {
            log.warn("写入缓存失败,key={}", key, e);
        }
    }

    /**
     * 按前缀批量清理缓存（cache-aside）：排期、教练、预约数据变更后调用，避免继续读到旧缓存
     */
    public void deleteByPrefix(String prefix) {
        try {
            Set<String> keys = redisTemplate.keys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清理缓存失败,prefix={}", prefix, e);
        }
    }
}
