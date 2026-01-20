package com.enterprise.scheduler.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Springdoc OpenAPI configuration for Task Scheduler Service
 * 
 * Access Swagger UI at: http://localhost:8082/swagger-ui.html
 * Access OpenAPI docs at: http://localhost:8082/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name:task-scheduler-service}")
    private String applicationName;

    @Value("${server.port:8082}")
    private String serverPort;

    @Bean
    public OpenAPI taskSchedulerOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        
        return new OpenAPI()
                .info(new Info()
                        .title("Task Scheduler Service API")
                        .description("""
                                MindFlow - Task Scheduler Service API Documentation
                                
                                This service provides:
                                - **Task Management**: Create, update, delete, and query tasks
                                - **Task Scheduling**: Quartz-based scheduled task execution
                                - **Quick Actions**: Pre-defined quick action templates
                                - **Task Execution**: Track task execution history and logs
                                
                                ## Authentication
                                Most endpoints require Bearer token authentication.
                                Use the Knowledge Q&A Service `/api/auth/login` endpoint to obtain a token.
                                
                                ## Task Types
                                - `SCHEDULED`: Cron-based scheduled tasks
                                - `WORKFLOW`: Multi-step workflow tasks
                                - `AI_AUTOMATION`: AI-powered automation tasks
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("MindFlow Team")
                                .email("support@enterprise-ai.com")
                                .url("https://github.com/enterprise-ai"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local Development Server"),
                        new Server()
                                .url("http://localhost:8080")
                                .description("Gateway Server")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter JWT token")));
    }
}
