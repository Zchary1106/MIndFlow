package com.enterprise.common.core.ratelimit;

import java.util.concurrent.TimeUnit;

/**
 * Rate Limit Handler - 限流处理器接口
 * 
 * 定义限流检查的标准接口，可以有多种实现：
 * - Redis 实现（分布式）
 * - 本地内存实现（单机）
 * 
 * @author Enterprise AI Team
 */
public interface RateLimitHandler {

    /**
     * 检查是否允许请求
     * 
     * @param key      限流 key
     * @param limit    最大请求数
     * @param window   时间窗口
     * @param timeUnit 时间单位
     * @return 限流结果
     */
    RateLimitResult checkLimit(String key, int limit, int window, TimeUnit timeUnit);

    /**
     * 限流结果
     */
    record RateLimitResult(
            boolean allowed,
            long currentCount,
            int limit,
            long waitTimeSeconds
    ) {
        public static RateLimitResult allowed(long count, int limit) {
            return new RateLimitResult(true, count, limit, 0);
        }

        public static RateLimitResult denied(long count, int limit, long waitTime) {
            return new RateLimitResult(false, count, limit, waitTime);
        }
    }
}
