package com.enterprise.scheduler.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Task Execution Message
 * Sent when a task needs to be executed
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskExecuteMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Task ID */
    private Long taskId;

    /** Task name */
    private String taskName;

    /** Task type: SCHEDULED, WORKFLOW, AI_AUTOMATION */
    private String taskType;

    /** Task configuration */
    private Map<String, Object> config;

    /** Priority (1-10) */
    private Integer priority;

    /** Timeout in seconds */
    private Integer timeoutSeconds;

    /** Creator ID */
    private Long creatorId;

    /** Execution ID (for tracking) */
    private Long executionId;

    /** Message creation time */
    private LocalDateTime createdAt;

    /** Retry count */
    private Integer retryCount;

    public static TaskExecuteMessage create(Long taskId, String taskName, 
            String taskType, Map<String, Object> config, Long creatorId) {
        return TaskExecuteMessage.builder()
                .taskId(taskId)
                .taskName(taskName)
                .taskType(taskType)
                .config(config)
                .priority(5)
                .timeoutSeconds(3600)
                .creatorId(creatorId)
                .createdAt(LocalDateTime.now())
                .retryCount(0)
                .build();
    }
}
