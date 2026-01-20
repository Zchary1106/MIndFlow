package com.enterprise.scheduler.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Task View Object for API response
 */
@Data
public class TaskVO {

    private Long id;

    private String name;

    private String description;

    private String type;

    private String status;

    private String schedule;

    private String config;

    private Integer priority;

    private Integer retryCount;

    private Integer maxRetries;

    private Long creatorId;

    private String creatorName;

    private LocalDateTime lastExecutionTime;

    private LocalDateTime nextExecutionTime;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /**
     * Quartz job key
     */
    private String jobKey;

    /**
     * Quartz trigger key
     */
    private String triggerKey;

    /**
     * Is currently scheduled in Quartz
     */
    private Boolean scheduled;

    /**
     * Total execution count
     */
    private Integer executionCount;

    /**
     * Success execution count
     */
    private Integer successCount;

    /**
     * Failed execution count
     */
    private Integer failedCount;
}
