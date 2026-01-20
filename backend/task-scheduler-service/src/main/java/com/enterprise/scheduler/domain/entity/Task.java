package com.enterprise.scheduler.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Task Entity
 */
@Data
@TableName("task")
public class Task implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * Task name
     */
    private String name;

    /**
     * Task description
     */
    private String description;

    /**
     * Task type: SCHEDULED, WORKFLOW, AI_AUTOMATION
     */
    private String type;

    /**
     * Task status: PENDING, RUNNING, SUCCESS, FAILED, CANCELLED, PAUSED
     */
    private String status;

    /**
     * Cron expression for scheduled tasks
     */
    private String schedule;

    /**
     * Task configuration (JSON)
     */
    private String config;

    /**
     * Task priority (1-10)
     */
    private Integer priority;

    /**
     * Current retry count
     */
    private Integer retryCount;

    /**
     * Maximum retries allowed
     */
    private Integer maxRetries;

    /**
     * Creator user ID
     */
    private Long creatorId;

    /**
     * Last execution time
     */
    private LocalDateTime lastExecutionTime;

    /**
     * Next scheduled execution time
     */
    private LocalDateTime nextExecutionTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
