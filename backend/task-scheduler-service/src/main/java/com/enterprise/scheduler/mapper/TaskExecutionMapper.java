package com.enterprise.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.scheduler.domain.entity.TaskExecution;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Task Execution Mapper
 */
@Mapper
public interface TaskExecutionMapper extends BaseMapper<TaskExecution> {

    /**
     * Find executions by task ID
     */
    @Select("SELECT * FROM task_execution WHERE task_id = #{taskId} ORDER BY created_at DESC")
    List<TaskExecution> findByTaskId(@Param("taskId") Long taskId);

    /**
     * Find recent executions with limit
     */
    @Select("SELECT * FROM task_execution WHERE task_id = #{taskId} ORDER BY created_at DESC LIMIT #{limit}")
    List<TaskExecution> findRecentByTaskId(@Param("taskId") Long taskId, @Param("limit") int limit);

    /**
     * Count executions by status for a task
     */
    @Select("SELECT status, COUNT(*) as count FROM task_execution WHERE task_id = #{taskId} GROUP BY status")
    List<Map<String, Object>> countByStatusForTask(@Param("taskId") Long taskId);

    /**
     * Find executions in time range
     */
    @Select("SELECT * FROM task_execution WHERE start_time >= #{startTime} AND start_time <= #{endTime} " +
            "ORDER BY start_time DESC")
    List<TaskExecution> findByTimeRange(@Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    /**
     * Find running executions
     */
    @Select("SELECT * FROM task_execution WHERE status = 'RUNNING'")
    List<TaskExecution> findRunning();

    /**
     * Calculate average duration for a task
     */
    @Select("SELECT AVG(duration_ms) FROM task_execution WHERE task_id = #{taskId} AND status = 'SUCCESS'")
    Double getAverageDuration(@Param("taskId") Long taskId);

    /**
     * Get execution statistics for dashboard
     */
    @Select("SELECT " +
            "COUNT(*) as total, " +
            "SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END) as success_count, " +
            "SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END) as failed_count, " +
            "AVG(duration_ms) as avg_duration " +
            "FROM task_execution WHERE start_time >= #{startTime}")
    Map<String, Object> getStatistics(@Param("startTime") LocalDateTime startTime);

    /**
     * Delete old executions (for cleanup)
     */
    @Select("DELETE FROM task_execution WHERE created_at < #{beforeTime}")
    int deleteOldExecutions(@Param("beforeTime") LocalDateTime beforeTime);
}
