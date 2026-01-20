package com.enterprise.gateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Fallback Controller for Gateway Service
 * Handles circuit breaker fallback responses
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    /**
     * Generic fallback for all services
     */
    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> genericFallback() {
        log.warn("Generic fallback triggered");
        return buildFallbackResponse("Service Unavailable", 
                "The requested service is temporarily unavailable. Please try again later.");
    }

    /**
     * Fallback for Knowledge QA Service
     */
    @GetMapping("/knowledge")
    public Mono<ResponseEntity<Map<String, Object>>> knowledgeFallback() {
        log.warn("Knowledge QA Service fallback triggered");
        return buildFallbackResponse("Knowledge QA Service Unavailable", 
                "The Knowledge QA service is temporarily unavailable. Please try again later.");
    }

    /**
     * Fallback for Task Scheduler Service
     */
    @GetMapping("/scheduler")
    public Mono<ResponseEntity<Map<String, Object>>> schedulerFallback() {
        log.warn("Task Scheduler Service fallback triggered");
        return buildFallbackResponse("Task Scheduler Service Unavailable", 
                "The Task Scheduler service is temporarily unavailable. Please try again later.");
    }

    /**
     * Fallback for AI Services (LLM/Embedding)
     */
    @GetMapping("/ai")
    public Mono<ResponseEntity<Map<String, Object>>> aiFallback() {
        log.warn("AI Service fallback triggered");
        return buildFallbackResponse("AI Service Unavailable", 
                "The AI service is temporarily unavailable. Please try again later.");
    }

    /**
     * Fallback for Authentication Service
     */
    @GetMapping("/auth")
    public Mono<ResponseEntity<Map<String, Object>>> authFallback() {
        log.warn("Auth Service fallback triggered");
        return buildFallbackResponse("Authentication Service Unavailable", 
                "The Authentication service is temporarily unavailable. Please try again later.");
    }

    /**
     * Build standard fallback response
     */
    private Mono<ResponseEntity<Map<String, Object>>> buildFallbackResponse(String error, String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("code", HttpStatus.SERVICE_UNAVAILABLE.value());
        response.put("error", error);
        response.put("message", message);
        response.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        response.put("suggestion", "Please retry after a few moments or contact support if the issue persists.");
        
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response));
    }
}
