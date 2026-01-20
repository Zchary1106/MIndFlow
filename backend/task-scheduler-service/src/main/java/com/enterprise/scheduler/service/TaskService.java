package com.enterprise.scheduler.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.scheduler.domain.dto.TaskDTO;
import com.enterprise.scheduler.domain.dto.TaskQueryDTO;
import com.enterprise.scheduler.domain.entity.Task;
import com.enterprise.scheduler.domain.vo.TaskVO;

import java.util.List;
import java.util.Map;

/**
 * Task Service Interface
 */
public interface TaskService {

    /**
     * Create a new task
     */
    TaskVO createTask(TaskDTO taskDTO, Long creatorId);

    /**
     * Update task
     */
    TaskVO updateTask(Long id, TaskDTO taskDTO);

    /**
     * Get task by ID
     */
    TaskVO getTaskById(Long id);

    /**
     * Delete task
     */
    void deleteTask(Long id);

    /**
     * Query tasks with pagination
     */
    Page<TaskVO> queryTasks(TaskQueryDTO queryDTO);

    /**
     * Pause a task
     */
    void pauseTask(Long id);

    /**
     * Resume a paused task
     */
    void resumeTask(Long id);

    /**
     * Trigger immediate execution
     */
    void triggerTask(Long id);

    /**
     * Get task statistics
     */
    Map<String, Object> getTaskStatistics();

    /**
     * Get all running tasks
     */
    List<TaskVO> getRunningTasks();

    /**
     * Schedule task in Quartz
     */
    void scheduleTask(Task task);

    /**
     * Unschedule task from Quartz
     */
    void unscheduleTask(Long taskId);

    /**
     * Reschedule task with new cron expression
     */
    void rescheduleTask(Long taskId, String newCron);
}
