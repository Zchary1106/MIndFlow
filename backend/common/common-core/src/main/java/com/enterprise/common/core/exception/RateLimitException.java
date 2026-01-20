package com.enterprise.common.core.exception;

/**
 * Rate limit exception (429)
 * Thrown when request rate limit is exceeded
 * 
 * @author Enterprise AI Team
 */
public class RateLimitException extends BusinessException {

    private static final long serialVersionUID = 1L;

    /**
     * 限流key
     */
    private String limitKey;

    /**
     * 限流阈值
     */
    private int limit;

    /**
     * 当前请求数
     */
    private long currentCount;

    /**
     * 重试等待时间（秒）
     */
    private long retryAfterSeconds;

    public RateLimitException(String message) {
        super(429, message);
    }

    public RateLimitException() {
        super(429, "Too many requests. Please try again later.");
    }

    public RateLimitException(int retryAfterSeconds) {
        super(429, "Too many requests. Please retry after " + retryAfterSeconds + " seconds.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public RateLimitException(String message, String limitKey, int limit, long currentCount) {
        super(429, message);
        this.limitKey = limitKey;
        this.limit = limit;
        this.currentCount = currentCount;
    }

    public RateLimitException(String message, String limitKey, int limit, long currentCount, long retryAfterSeconds) {
        super(429, message);
        this.limitKey = limitKey;
        this.limit = limit;
        this.currentCount = currentCount;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public String getLimitKey() {
        return limitKey;
    }

    public int getLimit() {
        return limit;
    }

    public long getCurrentCount() {
        return currentCount;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    @Override
    public String toString() {
        return String.format("RateLimitException{message='%s', key='%s', limit=%d, current=%d, retryAfter=%ds}",
                getMessage(), limitKey, limit, currentCount, retryAfterSeconds);
    }
}
