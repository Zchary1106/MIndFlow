package com.enterprise.scheduler.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.scheduler.domain.entity.TaskExecution;
import com.enterprise.scheduler.domain.vo.TaskExecutionVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Task Execution Service Interface
 */
public interface TaskExecutionService {

    /**
     * Get execution by ID
     */
    TaskExecutionVO getExecutionById(Long id);

    /**
     * Get executions for a task
     */
    Page<TaskExecutionVO> getExecutionsByTaskId(Long taskId, int pageNum, int pageSize);

    /**
     * Get recent executions for a task
     */
    List<TaskExecutionVO> getRecentExecutions(Long taskId, int limit);

    /**
     * Get all running executions
     */
    List<TaskExecutionVO> getRunningExecutions();

    /**
     * Get executions in time range
     */
    Page<TaskExecutionVO> getExecutionsByTimeRange(LocalDateTime startTime,
                                                    LocalDateTime endTime,
                                                    int pageNum, int pageSize);

    /**
     * Get execution statistics
     */
    Map<String, Object> getExecutionStatistics(LocalDateTime startTime);

    /**
     * Get statistics for a specific task
     */
    Map<String, Object> getTaskExecutionStats(Long taskId);

    /**
     * Clean up old execution logs
     */
    int cleanupOldExecutions(int daysToKeep);

    /**
     * Create execution record (internal use)
     */
    TaskExecution createExecution(Long taskId);

    /**
     * Update execution record (internal use)
     */
    void updateExecution(TaskExecution execution);

    /**
     * Update execution status and result
     *
     * @param executionId execution ID
     * @param status      status (SUCCESS, FAILED, etc.)
     * @param result      result message
     */
    void updateExecutionStatus(Long executionId, String status, String result);
}
