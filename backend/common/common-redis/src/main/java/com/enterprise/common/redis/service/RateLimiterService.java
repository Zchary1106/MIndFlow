package com.enterprise.common.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Rate Limiter Service - 基于 Redis 的分布式限流服务
 * 
 * 支持多种限流算法:
 * - 滑动窗口 (Sliding Window) - 默认，平滑限流
 * - 固定窗口 (Fixed Window) - 简单高效
 * - 令牌桶 (Token Bucket) - 支持突发流量
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String RATE_LIMIT_KEY_PREFIX = "rate_limit:";

    /**
     * 滑动窗口限流 Lua 脚本
     * 使用 Redis ZSET 实现滑动窗口
     * 
     * KEYS[1] - 限流key
     * ARGV[1] - 当前时间戳(毫秒)
     * ARGV[2] - 窗口大小(毫秒)
     * ARGV[3] - 最大请求数
     * ARGV[4] - 唯一请求ID
     */
    private static final String SLIDING_WINDOW_SCRIPT = """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local requestId = ARGV[4]
            
            -- 清除窗口外的请求
            local windowStart = now - window
            redis.call('ZREMRANGEBYSCORE', key, 0, windowStart)
            
            -- 获取当前窗口内的请求数
            local current = redis.call('ZCARD', key)
            
            if current < limit then
                -- 未超限，添加当前请求
                redis.call('ZADD', key, now, requestId)
                redis.call('PEXPIRE', key, window)
                return {1, current + 1, 0}
            else
                -- 已超限，计算需要等待的时间
                local oldestScore = redis.call('ZRANGE', key, 0, 0, 'WITHSCORES')
                local waitTime = 0
                if #oldestScore > 0 then
                    waitTime = oldestScore[2] + window - now
                end
                return {0, current, waitTime}
            end
            """;

    /**
     * 固定窗口限流 Lua 脚本
     * 使用简单的计数器实现
     */
    private static final String FIXED_WINDOW_SCRIPT = """
            local key = KEYS[1]
            local limit = tonumber(ARGV[1])
            local window = tonumber(ARGV[2])
            
            local current = redis.call('INCR', key)
            
            if current == 1 then
                redis.call('PEXPIRE', key, window)
            end
            
            if current <= limit then
                return {1, current, 0}
            else
                local ttl = redis.call('PTTL', key)
                return {0, current, ttl}
            end
            """;

    /**
     * 令牌桶限流 Lua 脚本
     * 
     * KEYS[1] - 令牌数量key
     * KEYS[2] - 最后填充时间key
     * ARGV[1] - 桶容量
     * ARGV[2] - 填充速率(每秒)
     * ARGV[3] - 当前时间戳(毫秒)
     * ARGV[4] - 过期时间(毫秒)
     */
    private static final String TOKEN_BUCKET_SCRIPT = """
            local tokens_key = KEYS[1]
            local timestamp_key = KEYS[2]
            local capacity = tonumber(ARGV[1])
            local rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local expire_time = tonumber(ARGV[4])
            
            local last_tokens = tonumber(redis.call('GET', tokens_key) or capacity)
            local last_time = tonumber(redis.call('GET', timestamp_key) or 0)
            
            local elapsed = math.max(0, now - last_time)
            local add_tokens = math.floor(elapsed * rate / 1000)
            local current_tokens = math.min(capacity, last_tokens + add_tokens)
            
            local allowed = 0
            if current_tokens >= 1 then
                current_tokens = current_tokens - 1
                allowed = 1
            end
            
            redis.call('SET', tokens_key, current_tokens, 'PX', expire_time)
            redis.call('SET', timestamp_key, now, 'PX', expire_time)
            
            local wait_time = 0
            if allowed == 0 then
                wait_time = math.ceil(1000 / rate)
            end
            
            return {allowed, current_tokens, wait_time}
            """;

    /**
     * 滑动窗口限流（默认）
     * 
     * @param key     限流key
     * @param limit   窗口内最大请求数
     * @param window  窗口大小
     * @param unit    时间单位
     * @return 是否允许请求
     */
    public RateLimitResult slidingWindowLimit(String key, int limit, int window, TimeUnit unit) {
        String fullKey = RATE_LIMIT_KEY_PREFIX + "sw:" + key;
        long windowMillis = unit.toMillis(window);
        long now = System.currentTimeMillis();
        String requestId = now + ":" + Thread.currentThread().getId() + ":" + Math.random();

        DefaultRedisScript<java.util.List> script = new DefaultRedisScript<>();
        script.setScriptText(SLIDING_WINDOW_SCRIPT);
        script.setResultType(java.util.List.class);

        try {
            @SuppressWarnings("unchecked")
            java.util.List<Long> result = redisTemplate.execute(
                    script,
                    Collections.singletonList(fullKey),
                    now, windowMillis, limit, requestId
            );

            if (result != null && result.size() >= 3) {
                boolean allowed = result.get(0) == 1L;
                long currentCount = result.get(1);
                long waitTime = result.get(2);
                return new RateLimitResult(allowed, currentCount, limit, waitTime);
            }
        } catch (Exception e) {
            log.error("Rate limit sliding window error for key: {}", key, e);
            // 降级：限流失败时允许通过
            return RateLimitResult.allowed(0, limit);
        }

        return RateLimitResult.allowed(0, limit);
    }

    /**
     * 固定窗口限流
     */
    public RateLimitResult fixedWindowLimit(String key, int limit, int window, TimeUnit unit) {
        String fullKey = RATE_LIMIT_KEY_PREFIX + "fw:" + key;
        long windowMillis = unit.toMillis(window);

        DefaultRedisScript<java.util.List> script = new DefaultRedisScript<>();
        script.setScriptText(FIXED_WINDOW_SCRIPT);
        script.setResultType(java.util.List.class);

        try {
            @SuppressWarnings("unchecked")
            java.util.List<Long> result = redisTemplate.execute(
                    script,
                    Collections.singletonList(fullKey),
                    limit, windowMillis
            );

            if (result != null && result.size() >= 3) {
                boolean allowed = result.get(0) == 1L;
                long currentCount = result.get(1);
                long waitTime = result.get(2);
                return new RateLimitResult(allowed, currentCount, limit, waitTime);
            }
        } catch (Exception e) {
            log.error("Rate limit fixed window error for key: {}", key, e);
            return RateLimitResult.allowed(0, limit);
        }

        return RateLimitResult.allowed(0, limit);
    }

    /**
     * 令牌桶限流
     * 
     * @param key      限流key
     * @param capacity 桶容量（最大令牌数）
     * @param rate     每秒填充令牌数
     * @return 限流结果
     */
    public RateLimitResult tokenBucketLimit(String key, int capacity, int rate) {
        String tokensKey = RATE_LIMIT_KEY_PREFIX + "tb:tokens:" + key;
        String timestampKey = RATE_LIMIT_KEY_PREFIX + "tb:ts:" + key;
        long now = System.currentTimeMillis();
        // 2倍容量填满时间作为过期时间
        long expireTime = (long) (capacity * 1000.0 / rate * 2);

        DefaultRedisScript<java.util.List> script = new DefaultRedisScript<>();
        script.setScriptText(TOKEN_BUCKET_SCRIPT);
        script.setResultType(java.util.List.class);

        try {
            @SuppressWarnings("unchecked")
            java.util.List<Long> result = redisTemplate.execute(
                    script,
                    java.util.Arrays.asList(tokensKey, timestampKey),
                    capacity, rate, now, expireTime
            );

            if (result != null && result.size() >= 3) {
                boolean allowed = result.get(0) == 1L;
                long tokens = result.get(1);
                long waitTime = result.get(2);
                return new RateLimitResult(allowed, tokens, capacity, waitTime);
            }
        } catch (Exception e) {
            log.error("Rate limit token bucket error for key: {}", key, e);
            return RateLimitResult.allowed(0, capacity);
        }

        return RateLimitResult.allowed(0, capacity);
    }

    /**
     * 简单限流（使用滑动窗口）
     * 
     * @param key     限流key
     * @param limit   每秒最大请求数
     * @return 是否允许
     */
    public boolean isAllowed(String key, int limit) {
        return slidingWindowLimit(key, limit, 1, TimeUnit.SECONDS).isAllowed();
    }

    /**
     * 简单限流检查
     */
    public boolean isAllowed(String key, int limit, int window, TimeUnit unit) {
        return slidingWindowLimit(key, limit, window, unit).isAllowed();
    }

    /**
     * 获取剩余配额
     */
    public long getRemainingQuota(String key, int limit, int window, TimeUnit unit) {
        RateLimitResult result = slidingWindowLimit(key, limit, window, unit);
        return Math.max(0, limit - result.getCurrentCount());
    }

    /**
     * 限流结果
     */
    public record RateLimitResult(
            boolean allowed,
            long currentCount,
            int limit,
            long waitTimeMillis
    ) {
        public static RateLimitResult allowed(long count, int limit) {
            return new RateLimitResult(true, count, limit, 0);
        }

        public static RateLimitResult denied(long count, int limit, long waitTime) {
            return new RateLimitResult(false, count, limit, waitTime);
        }

        public boolean isAllowed() {
            return allowed;
        }

        public long getWaitTimeSeconds() {
            return (waitTimeMillis + 999) / 1000; // 向上取整
        }

        public long getCurrentCount() {
            return currentCount;
        }
    }
}
