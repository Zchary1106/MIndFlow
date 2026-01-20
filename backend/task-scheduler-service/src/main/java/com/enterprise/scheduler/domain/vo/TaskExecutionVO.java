package com.enterprise.scheduler.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Task Execution View Object
 */
@Data
public class TaskExecutionVO {

    private Long id;

    private Long taskId;

    private String taskName;

    private String status;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer durationMs;

    private String result;

    private String errorMessage;

    private String executorInstance;

    private LocalDateTime createdAt;

    /**
     * Formatted duration string (e.g., "2m 30s")
     */
    private String durationFormatted;
}
