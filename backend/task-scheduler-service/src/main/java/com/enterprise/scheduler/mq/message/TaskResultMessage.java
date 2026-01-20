package com.enterprise.scheduler.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Task Result Message
 * Sent when a task execution completes
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResultMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Task ID */
    private Long taskId;

    /** Execution ID */
    private Long executionId;

    /** Task name */
    private String taskName;

    /** Execution status: SUCCESS, FAILED, TIMEOUT, CANCELLED */
    private String status;

    /** Execution result/output */
    private String result;

    /** Error message if failed */
    private String errorMessage;

    /** Start time */
    private LocalDateTime startTime;

    /** End time */
    private LocalDateTime endTime;

    /** Duration in milliseconds */
    private Long durationMs;

    /** Creator ID (for notification) */
    private Long creatorId;

    public static TaskResultMessage success(Long taskId, Long executionId, 
            String taskName, String result, Long creatorId, long durationMs) {
        return TaskResultMessage.builder()
                .taskId(taskId)
                .executionId(executionId)
                .taskName(taskName)
                .status("SUCCESS")
                .result(result)
                .creatorId(creatorId)
                .durationMs(durationMs)
                .endTime(LocalDateTime.now())
                .build();
    }

    public static TaskResultMessage failed(Long taskId, Long executionId,
            String taskName, String errorMessage, Long creatorId, long durationMs) {
        return TaskResultMessage.builder()
                .taskId(taskId)
                .executionId(executionId)
                .taskName(taskName)
                .status("FAILED")
                .errorMessage(errorMessage)
                .creatorId(creatorId)
                .durationMs(durationMs)
                .endTime(LocalDateTime.now())
                .build();
    }
}
