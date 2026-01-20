package com.enterprise.knowledge.util;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * 分布式锁注解
 * 用于方法级别的分布式锁控制
 * 
 * @author Enterprise AI Team
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DistributedLock {

    /**
     * 锁的 key，支持 SpEL 表达式
     * 例如: "#userId" 或 "'document:' + #documentId"
     */
    String key();

    /**
     * 等待时间（获取锁的最大等待时间）
     */
    long waitTime() default 10;

    /**
     * 锁持有时间（自动释放时间）
     */
    long leaseTime() default 30;

    /**
     * 时间单位
     */
    TimeUnit timeUnit() default TimeUnit.SECONDS;

    /**
     * 获取锁失败时的错误信息
     */
    String errorMessage() default "系统繁忙，请稍后重试";
}
