package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.knowledge.client.AIServiceClient;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统监控控制器
 * 提供熔断器状态、系统健康等监控接口
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/monitor")
@RequiredArgsConstructor
@Tag(name = "Monitor", description = "系统监控接口")
public class MonitorController {

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final AIServiceClient aiServiceClient;

    /**
     * 获取所有熔断器状态
     */
    @GetMapping("/circuit-breakers")
    @Operation(summary = "获取熔断器状态", description = "获取所有熔断器的当前状态")
    public Result<List<Map<String, Object>>> getCircuitBreakerStatus() {
        List<Map<String, Object>> statuses = new ArrayList<>();
        
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(cb -> {
            Map<String, Object> status = new HashMap<>();
            status.put("name", cb.getName());
            status.put("state", cb.getState().name());
            status.put("failureRate", cb.getMetrics().getFailureRate());
            status.put("slowCallRate", cb.getMetrics().getSlowCallRate());
            status.put("bufferedCalls", cb.getMetrics().getNumberOfBufferedCalls());
            status.put("failedCalls", cb.getMetrics().getNumberOfFailedCalls());
            status.put("successfulCalls", cb.getMetrics().getNumberOfSuccessfulCalls());
            status.put("notPermittedCalls", cb.getMetrics().getNumberOfNotPermittedCalls());
            statuses.add(status);
        });
        
        return Result.success(statuses);
    }

    /**
     * 获取 AI 服务熔断器状态
     */
    @GetMapping("/circuit-breakers/ai")
    @Operation(summary = "获取 AI 服务熔断器状态", description = "获取 AI 服务专用熔断器的详细状态")
    public Result<Map<String, Object>> getAIServiceCircuitBreakerStatus() {
        return Result.success(aiServiceClient.getCircuitBreakerStatus());
    }

    /**
     * 手动重置熔断器
     */
    @PostMapping("/circuit-breakers/{name}/reset")
    @Operation(summary = "重置熔断器", description = "手动将熔断器重置为关闭状态")
    public Result<String> resetCircuitBreaker(@PathVariable String name) {
        try {
            CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(name);
            circuitBreaker.reset();
            log.info("Circuit breaker {} has been reset", name);
            return Result.success("熔断器 " + name + " 已重置");
        } catch (Exception e) {
            log.error("Failed to reset circuit breaker {}: {}", name, e.getMessage());
            return Result.fail("重置失败: " + e.getMessage());
        }
    }

    /**
     * 手动触发熔断器打开（测试用）
     */
    @PostMapping("/circuit-breakers/{name}/force-open")
    @Operation(summary = "强制打开熔断器", description = "测试用 - 强制将熔断器设为打开状态")
    public Result<String> forceOpenCircuitBreaker(@PathVariable String name) {
        try {
            CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(name);
            circuitBreaker.transitionToOpenState();
            log.warn("Circuit breaker {} has been forced to OPEN state", name);
            return Result.success("熔断器 " + name + " 已强制打开");
        } catch (Exception e) {
            log.error("Failed to force open circuit breaker {}: {}", name, e.getMessage());
            return Result.fail("操作失败: " + e.getMessage());
        }
    }

    /**
     * 系统健康检查
     */
    @GetMapping("/health")
    @Operation(summary = "系统健康检查", description = "检查各组件的健康状态")
    public Result<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        
        // 服务状态
        health.put("status", "UP");
        health.put("timestamp", System.currentTimeMillis());
        
        // 熔断器状态
        Map<String, String> circuitBreakers = new HashMap<>();
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(cb -> {
            circuitBreakers.put(cb.getName(), cb.getState().name());
        });
        health.put("circuitBreakers", circuitBreakers);
        
        // 检查是否有熔断器处于打开状态
        boolean hasOpenCircuitBreaker = circuitBreakerRegistry.getAllCircuitBreakers()
            .stream()
            .anyMatch(cb -> cb.getState() == CircuitBreaker.State.OPEN);
        
        if (hasOpenCircuitBreaker) {
            health.put("status", "DEGRADED");
            health.put("message", "部分服务降级运行中");
        }
        
        return Result.success(health);
    }
}
