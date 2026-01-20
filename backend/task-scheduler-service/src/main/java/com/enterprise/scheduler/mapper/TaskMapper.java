package com.enterprise.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.scheduler.domain.entity.Task;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Task Mapper
 */
@Mapper
public interface TaskMapper extends BaseMapper<Task> {

    /**
     * Find tasks that are due for execution
     */
    @Select("SELECT * FROM task WHERE status = 'PENDING' AND next_execution_time <= NOW()")
    List<Task> findDueTasks();

    /**
     * Find tasks by status
     */
    @Select("SELECT * FROM task WHERE status = #{status}")
    List<Task> findByStatus(@Param("status") String status);

    /**
     * Update task status
     */
    @Update("UPDATE task SET status = #{status}, updated_at = NOW() WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * Update last and next execution time
     */
    @Update("UPDATE task SET last_execution_time = #{lastTime}, next_execution_time = #{nextTime}, " +
            "updated_at = NOW() WHERE id = #{id}")
    int updateExecutionTime(@Param("id") Long id,
                           @Param("lastTime") LocalDateTime lastTime,
                           @Param("nextTime") LocalDateTime nextTime);

    /**
     * Increment retry count
     */
    @Update("UPDATE task SET retry_count = retry_count + 1, updated_at = NOW() WHERE id = #{id}")
    int incrementRetryCount(@Param("id") Long id);

    /**
     * Reset retry count
     */
    @Update("UPDATE task SET retry_count = 0, updated_at = NOW() WHERE id = #{id}")
    int resetRetryCount(@Param("id") Long id);

    /**
     * Count tasks by creator
     */
    @Select("SELECT COUNT(*) FROM task WHERE creator_id = #{creatorId}")
    int countByCreatorId(@Param("creatorId") Long creatorId);

    /**
     * Find paused tasks for a specific type
     */
    @Select("SELECT * FROM task WHERE type = #{type} AND status = 'PAUSED'")
    List<Task> findPausedByType(@Param("type") String type);
}
