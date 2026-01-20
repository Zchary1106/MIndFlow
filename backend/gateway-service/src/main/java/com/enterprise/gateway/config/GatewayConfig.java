package com.enterprise.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gateway Route Configuration
 * Defines routing rules for all microservices
 */
@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Knowledge Q&A Service Routes
                .route("knowledge-qa-documents", r -> r
                        .path("/api/documents/**")
                        .filters(f -> f
                                .addRequestHeader("X-Gateway-Source", "gateway"))
                        .uri("lb://knowledge-qa-service"))

                .route("knowledge-qa-qa", r -> r
                        .path("/api/qa/**")
                        .filters(f -> f
                                .addRequestHeader("X-Gateway-Source", "gateway"))
                        .uri("lb://knowledge-qa-service"))

                // Task Scheduler Service Routes
                .route("task-scheduler", r -> r
                        .path("/api/tasks/**")
                        .filters(f -> f
                                .addRequestHeader("X-Gateway-Source", "gateway"))
                        .uri("lb://task-scheduler-service"))

                // Auth Routes - routed to knowledge-qa-service where AuthController exists
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .filters(f -> f
                                .addRequestHeader("X-Gateway-Source", "gateway"))
                        .uri("lb://knowledge-qa-service"))

                // Agent Routes
                .route("agent-service", r -> r
                        .path("/api/agent/**")
                        .filters(f -> f
                                .addRequestHeader("X-Gateway-Source", "gateway"))
                        .uri("lb://knowledge-qa-service"))

                .build();
    }
}
