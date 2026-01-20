package com.enterprise.knowledge.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j 熔断器配置
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Configuration
public class Resilience4jConfig {

    /**
     * 熔断器注册表
     */
    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        // 默认配置
        CircuitBreakerConfig defaultConfig = CircuitBreakerConfig.custom()
            // 失败率阈值，超过50%触发熔断
            .failureRateThreshold(50)
            // 慢调用率阈值
            .slowCallRateThreshold(80)
            // 慢调用时间阈值
            .slowCallDurationThreshold(Duration.ofSeconds(10))
            // 半开状态允许的调用次数
            .permittedNumberOfCallsInHalfOpenState(3)
            // 滑动窗口大小
            .slidingWindowSize(10)
            // 滑动窗口类型
            .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
            // 最小调用次数（达到后才开始计算失败率）
            .minimumNumberOfCalls(5)
            // 熔断器打开后等待时间
            .waitDurationInOpenState(Duration.ofSeconds(30))
            // 自动从半开转换到关闭
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            // 记录的异常类型
            .recordExceptions(Exception.class)
            // 忽略的异常类型
            .ignoreExceptions(IllegalArgumentException.class)
            .build();

        return CircuitBreakerRegistry.of(defaultConfig);
    }

    /**
     * AI 服务熔断器 - 更宽松的配置
     */
    @Bean
    public CircuitBreaker aiServiceCircuitBreaker(CircuitBreakerRegistry registry) {
        CircuitBreakerConfig aiConfig = CircuitBreakerConfig.custom()
            .failureRateThreshold(60)
            .slowCallRateThreshold(90)
            .slowCallDurationThreshold(Duration.ofSeconds(30)) // AI 服务可能较慢
            .permittedNumberOfCallsInHalfOpenState(2)
            .slidingWindowSize(10)
            .minimumNumberOfCalls(3)
            .waitDurationInOpenState(Duration.ofSeconds(60)) // 等待更长时间
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            .build();

        CircuitBreaker circuitBreaker = registry.circuitBreaker("aiService", aiConfig);
        
        // 添加事件监听
        circuitBreaker.getEventPublisher()
            .onStateTransition(event -> 
                log.warn("AI Service Circuit Breaker state changed: {} -> {}", 
                    event.getStateTransition().getFromState(),
                    event.getStateTransition().getToState()))
            .onFailureRateExceeded(event -> 
                log.error("AI Service Circuit Breaker failure rate exceeded: {}%", 
                    event.getFailureRate()))
            .onSlowCallRateExceeded(event -> 
                log.warn("AI Service Circuit Breaker slow call rate exceeded: {}%", 
                    event.getSlowCallRate()));

        return circuitBreaker;
    }

    /**
     * 知识库服务熔断器
     */
    @Bean
    public CircuitBreaker knowledgeServiceCircuitBreaker(CircuitBreakerRegistry registry) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .failureRateThreshold(50)
            .slowCallDurationThreshold(Duration.ofSeconds(5))
            .permittedNumberOfCallsInHalfOpenState(3)
            .slidingWindowSize(10)
            .minimumNumberOfCalls(5)
            .waitDurationInOpenState(Duration.ofSeconds(30))
            .automaticTransitionFromOpenToHalfOpenEnabled(true)
            .build();

        return registry.circuitBreaker("knowledgeService", config);
    }

    /**
     * 超时配置
     */
    @Bean
    public TimeLimiterConfig timeLimiterConfig() {
        return TimeLimiterConfig.custom()
            .timeoutDuration(Duration.ofSeconds(30))
            .cancelRunningFuture(true)
            .build();
    }
}
