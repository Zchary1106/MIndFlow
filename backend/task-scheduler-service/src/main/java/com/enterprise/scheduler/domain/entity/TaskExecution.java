package com.enterprise.scheduler.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Task Execution Log Entity
 */
@Data
@TableName("task_execution")
public class TaskExecution implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * Associated task ID
     */
    private Long taskId;

    /**
     * Execution status: RUNNING, SUCCESS, FAILED
     */
    private String status;

    /**
     * Start time
     */
    private LocalDateTime startTime;

    /**
     * End time
     */
    private LocalDateTime endTime;

    /**
     * Duration in milliseconds
     */
    private Integer durationMs;

    /**
     * Execution result or output
     */
    private String result;

    /**
     * Error message if failed
     */
    private String errorMessage;

    /**
     * Stack trace for debugging
     */
    private String stackTrace;

    /**
     * Executor instance ID
     */
    private String executorInstance;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
