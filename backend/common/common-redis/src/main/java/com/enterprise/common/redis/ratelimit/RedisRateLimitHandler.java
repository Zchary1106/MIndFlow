package com.enterprise.common.redis.ratelimit;

import com.enterprise.common.core.ratelimit.RateLimitHandler;
import com.enterprise.common.redis.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Redis Rate Limit Handler - 基于 Redis 的限流处理器
 * 
 * 使用 Redis 实现分布式限流，支持集群环境
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisRateLimitHandler implements RateLimitHandler {

    private final RateLimiterService rateLimiterService;

    @Override
    public RateLimitResult checkLimit(String key, int limit, int window, TimeUnit timeUnit) {
        try {
            RateLimiterService.RateLimitResult result = 
                    rateLimiterService.slidingWindowLimit(key, limit, window, timeUnit);
            
            return new RateLimitResult(
                    result.isAllowed(),
                    result.getCurrentCount(),
                    limit,
                    result.getWaitTimeSeconds()
            );
        } catch (Exception e) {
            log.error("Redis rate limit check failed for key: {}, fallback to allow", key, e);
            // 降级策略：Redis 异常时允许通过
            return RateLimitResult.allowed(0, limit);
        }
    }
}
