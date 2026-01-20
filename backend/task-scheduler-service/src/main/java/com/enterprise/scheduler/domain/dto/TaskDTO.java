package com.enterprise.scheduler.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Task Create/Update DTO
 */
@Data
public class TaskDTO {

    private Long id;

    @NotBlank(message = "Task name is required")
    @Size(max = 255, message = "Task name must not exceed 255 characters")
    private String name;

    private String description;

    @NotBlank(message = "Task type is required")
    private String type;

    /**
     * Cron expression (required for SCHEDULED type)
     */
    private String schedule;

    /**
     * Task configuration in JSON format
     */
    private String config;

    /**
     * Priority 1-10, default 5
     */
    private Integer priority = 5;

    /**
     * Maximum retry attempts
     */
    private Integer maxRetries = 3;

    /**
     * Job class name for custom jobs
     */
    private String jobClassName;

    /**
     * HTTP URL for HTTP callback tasks
     */
    private String httpUrl;

    /**
     * HTTP method (GET, POST, PUT, DELETE)
     */
    private String httpMethod;

    /**
     * HTTP headers in JSON format
     */
    private String httpHeaders;

    /**
     * HTTP body for POST/PUT requests
     */
    private String httpBody;
}
