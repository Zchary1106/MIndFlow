package com.enterprise.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * API Information Controller
 * Provides API documentation and service information
 * 
 * @author Enterprise AI Team
 */
@RestController
@RequestMapping("/api")
public class ApiInfoController {

    @Value("${spring.application.name:gateway-service}")
    private String applicationName;

    @Value("${spring.application.version:1.0.0}")
    private String applicationVersion;

    private final RouteLocator routeLocator;

    public ApiInfoController(RouteLocator routeLocator) {
        this.routeLocator = routeLocator;
    }

    /**
     * Get API information
     */
    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> getApiInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "MindFlow API");
        info.put("version", applicationVersion);
        info.put("gateway", applicationName);
        info.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        
        Map<String, String> endpoints = new LinkedHashMap<>();
        endpoints.put("authentication", "/api/auth/**");
        endpoints.put("documents", "/api/documents/**");
        endpoints.put("qa", "/api/qa/**");
        endpoints.put("tasks", "/api/tasks/**");
        endpoints.put("executions", "/api/executions/**");
        info.put("endpoints", endpoints);
        
        Map<String, String> docs = new LinkedHashMap<>();
        docs.put("swagger", "/swagger-ui.html");
        docs.put("openapi", "/v3/api-docs");
        info.put("documentation", docs);
        
        return Mono.just(ResponseEntity.ok(info));
    }

    /**
     * Get available services
     */
    @GetMapping("/services")
    public Mono<ResponseEntity<Map<String, Object>>> getServices() {
        Map<String, Object> result = new HashMap<>();
        
        List<Map<String, Object>> services = new ArrayList<>();
        
        // Knowledge QA Service
        Map<String, Object> knowledgeService = new HashMap<>();
        knowledgeService.put("name", "Knowledge QA Service");
        knowledgeService.put("id", "knowledge-qa-service");
        knowledgeService.put("description", "Document management and Q&A service");
        knowledgeService.put("endpoints", Arrays.asList("/api/documents", "/api/qa", "/api/auth"));
        services.add(knowledgeService);
        
        // Task Scheduler Service
        Map<String, Object> schedulerService = new HashMap<>();
        schedulerService.put("name", "Task Scheduler Service");
        schedulerService.put("id", "task-scheduler-service");
        schedulerService.put("description", "Task scheduling and execution service");
        schedulerService.put("endpoints", Arrays.asList("/api/tasks", "/api/executions"));
        services.add(schedulerService);
        
        // LLM Service
        Map<String, Object> llmService = new HashMap<>();
        llmService.put("name", "LLM Service");
        llmService.put("id", "llm-service");
        llmService.put("description", "Large Language Model inference service");
        llmService.put("endpoints", Arrays.asList("/api/llm"));
        services.add(llmService);
        
        // Embedding Service
        Map<String, Object> embeddingService = new HashMap<>();
        embeddingService.put("name", "Embedding Service");
        embeddingService.put("id", "embedding-service");
        embeddingService.put("description", "Text embedding generation service");
        embeddingService.put("endpoints", Arrays.asList("/api/embedding"));
        services.add(embeddingService);
        
        result.put("services", services);
        result.put("count", services.size());
        
        return Mono.just(ResponseEntity.ok(result));
    }

    /**
     * Get gateway routes
     */
    @GetMapping("/routes")
    public Mono<ResponseEntity<Map<String, Object>>> getRoutes() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> routes = new ArrayList<>();
        
        return routeLocator.getRoutes()
                .map(route -> {
                    Map<String, Object> routeInfo = new HashMap<>();
                    routeInfo.put("id", route.getId());
                    routeInfo.put("uri", route.getUri().toString());
                    routeInfo.put("order", route.getOrder());
                    return routeInfo;
                })
                .collectList()
                .map(routeList -> {
                    result.put("routes", routeList);
                    result.put("count", routeList.size());
                    return ResponseEntity.ok(result);
                });
    }
}
