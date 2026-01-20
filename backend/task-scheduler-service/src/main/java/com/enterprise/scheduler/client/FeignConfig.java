package com.enterprise.scheduler.client;

import feign.Logger;
import feign.Request;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

/**
 * Feign 客户端配置
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Configuration
public class FeignConfig {

    /**
     * 日志级别
     * NONE: 不记录日志
     * BASIC: 只记录请求方法、URL、响应状态码、执行时间
     * HEADERS: 在 BASIC 基础上，额外记录请求和响应的头信息
     * FULL: 记录所有请求和响应的详细信息
     */
    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    /**
     * 超时配置
     */
    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(
            5, TimeUnit.SECONDS,   // 连接超时
            30, TimeUnit.SECONDS,  // 读取超时
            true                   // 跟随重定向
        );
    }

    /**
     * 重试策略
     */
    @Bean
    public Retryer retryer() {
        // 初始间隔 100ms，最大间隔 1s，最多重试 3 次
        return new Retryer.Default(100, 1000, 3);
    }

    /**
     * 错误解码器
     */
    @Bean
    public ErrorDecoder errorDecoder() {
        return new FeignErrorDecoder();
    }

    /**
     * 自定义错误解码器
     */
    public static class FeignErrorDecoder implements ErrorDecoder {
        
        private final ErrorDecoder defaultDecoder = new Default();

        @Override
        public Exception decode(String methodKey, feign.Response response) {
            log.error("Feign call failed: method={}, status={}, reason={}", 
                methodKey, response.status(), response.reason());
            
            switch (response.status()) {
                case 400:
                    return new FeignClientException("请求参数错误", response.status());
                case 401:
                    return new FeignClientException("未授权访问", response.status());
                case 403:
                    return new FeignClientException("禁止访问", response.status());
                case 404:
                    return new FeignClientException("资源不存在", response.status());
                case 429:
                    return new FeignClientException("请求过于频繁", response.status());
                case 500:
                    return new FeignClientException("服务内部错误", response.status());
                case 503:
                    return new FeignClientException("服务不可用", response.status());
                default:
                    return defaultDecoder.decode(methodKey, response);
            }
        }
    }

    /**
     * Feign 客户端异常
     */
    public static class FeignClientException extends RuntimeException {
        private final int status;

        public FeignClientException(String message, int status) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }
    }
}
