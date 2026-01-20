package com.enterprise.knowledge.config;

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
 * Springdoc OpenAPI configuration for Knowledge Q&A Service
 * 
 * Access Swagger UI at: http://localhost:8081/swagger-ui.html
 * Access OpenAPI docs at: http://localhost:8081/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name:knowledge-qa-service}")
    private String applicationName;

    @Value("${server.port:8081}")
    private String serverPort;

    @Bean
    public OpenAPI knowledgeQaOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        
        return new OpenAPI()
                .info(new Info()
                        .title("Knowledge Q&A Service API")
                        .description("""
                                MindFlow - Knowledge Q&A Service API Documentation
                                
                                This service provides:
                                - **Document Management**: Upload, parse, and vectorize documents
                                - **Q&A System**: AI-powered question answering based on knowledge base
                                - **Agent**: Intelligent agent for complex tasks
                                - **Authentication**: User authentication and authorization
                                
                                ## Authentication
                                Most endpoints require Bearer token authentication.
                                Use the `/api/auth/login` endpoint to obtain a token.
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
