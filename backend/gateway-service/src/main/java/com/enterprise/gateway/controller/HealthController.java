package com.enterprise.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Health Check Controller for Gateway Service
 * 
 * @author Enterprise AI Team
 */
@RestController
@RequestMapping("/health")
@RequiredArgsConstructor
public class HealthController {

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final WebClient.Builder webClientBuilder;

    @Value("${spring.application.name:gateway-service}")
    private String applicationName;

    @Value("${server.port:8080}")
    private String serverPort;

    /**
     * Basic health check
     */
    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", applicationName);
        health.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        
        return Mono.just(ResponseEntity.ok(health));
    }

    /**
     * Liveness probe for Kubernetes
     */
    @GetMapping("/liveness")
    public Mono<ResponseEntity<Map<String, String>>> liveness() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        
        return Mono.just(ResponseEntity.ok(response));
    }

    /**
     * Readiness probe for Kubernetes
     */
    @GetMapping("/readiness")
    public Mono<ResponseEntity<Map<String, Object>>> readiness() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        
        // Check Redis connectivity
        Mono<Boolean> redisCheck = redisTemplate.opsForValue()
                .set("health:check", "ok")
                .timeout(Duration.ofSeconds(2))
                .onErrorReturn(false)
                .map(result -> true)
                .defaultIfEmpty(false);
        
        return redisCheck.map(redisUp -> {
            Map<String, Object> dependencies = new HashMap<>();
            dependencies.put("redis", redisUp ? "UP" : "DOWN");
            response.put("dependencies", dependencies);
            
            if (!redisUp) {
                response.put("status", "DEGRADED");
            }
            
            return ResponseEntity.ok(response);
        });
    }

    /**
     * Detailed health information
     */
    @GetMapping("/info")
    public Mono<ResponseEntity<Map<String, Object>>> info() {
        Map<String, Object> info = new HashMap<>();
        info.put("service", applicationName);
        info.put("port", serverPort);
        info.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        info.put("javaVersion", System.getProperty("java.version"));
        info.put("osName", System.getProperty("os.name"));
        
        // Memory info
        Runtime runtime = Runtime.getRuntime();
        Map<String, Object> memory = new HashMap<>();
        memory.put("total", formatBytes(runtime.totalMemory()));
        memory.put("free", formatBytes(runtime.freeMemory()));
        memory.put("used", formatBytes(runtime.totalMemory() - runtime.freeMemory()));
        memory.put("max", formatBytes(runtime.maxMemory()));
        info.put("memory", memory);
        
        return Mono.just(ResponseEntity.ok(info));
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.2f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
