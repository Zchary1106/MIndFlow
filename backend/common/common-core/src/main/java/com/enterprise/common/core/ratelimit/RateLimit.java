package com.enterprise.common.core.ratelimit;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * Rate Limit Annotation - 接口限流注解
 * 
 * 支持多种限流策略:
 * - 全局限流: 所有请求共享配额
 * - 用户限流: 每个用户独立配额
 * - IP限流: 每个IP独立配额
 * 
 * 使用示例:
 * <pre>
 * // 每秒最多10次请求
 * @RateLimit(limit = 10, window = 1, timeUnit = TimeUnit.SECONDS)
 * 
 * // 每分钟每用户最多100次请求
 * @RateLimit(limit = 100, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.USER)
 * 
 * // 自定义限流key
 * @RateLimit(limit = 5, window = 1, key = "sms:send")
 * </pre>
 * 
 * @author Enterprise AI Team
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * 限流key前缀，默认使用方法全限定名
     * 支持 SpEL 表达式，如: "#userId", "#request.getRemoteAddr()"
     */
    String key() default "";

    /**
     * 时间窗口内最大请求数
     */
    int limit() default 100;

    /**
     * 时间窗口大小
     */
    int window() default 1;

    /**
     * 时间单位，默认秒
     */
    TimeUnit timeUnit() default TimeUnit.SECONDS;

    /**
     * 限流类型
     */
    LimitType type() default LimitType.DEFAULT;

    /**
     * 限流提示信息
     */
    String message() default "请求过于频繁，请稍后再试";

    /**
     * 限流类型枚举
     */
    enum LimitType {
        /**
         * 默认策略 - 针对整个接口限流
         */
        DEFAULT,
        
        /**
         * 按IP限流 - 每个IP独立计数
         */
        IP,
        
        /**
         * 按用户限流 - 每个用户独立计数
         */
        USER,
        
        /**
         * 按IP+用户限流 - IP和用户组合计数
         */
        IP_USER,
        
        /**
         * 自定义 - 完全使用key中的SpEL表达式
         */
        CUSTOM
    }
}
