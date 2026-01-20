package com.enterprise.scheduler.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.domain.R;
import com.enterprise.scheduler.domain.dto.TaskDTO;
import com.enterprise.scheduler.domain.dto.TaskQueryDTO;
import com.enterprise.scheduler.domain.vo.TaskExecutionVO;
import com.enterprise.scheduler.domain.vo.TaskVO;
import com.enterprise.scheduler.service.TaskExecutionService;
import com.enterprise.scheduler.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Task Management Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final TaskExecutionService taskExecutionService;

    /**
     * Create a new task
     */
    @PostMapping
    public R<TaskVO> createTask(@Valid @RequestBody TaskDTO taskDTO,
                                @RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        TaskVO task = taskService.createTask(taskDTO, userId);
    return R.success(task);
    }

    /**
     * Update task
     */
    @PutMapping("/{id}")
    public R<TaskVO> updateTask(@PathVariable Long id, @Valid @RequestBody TaskDTO taskDTO) {
        TaskVO task = taskService.updateTask(id, taskDTO);
    return R.success(task);
    }

    /**
     * Get task by ID
     */
    @GetMapping("/{id}")
    public R<TaskVO> getTask(@PathVariable Long id) {
        TaskVO task = taskService.getTaskById(id);
    return R.success(task);
    }

    /**
     * Delete task
     */
    @DeleteMapping("/{id}")
    public R<Void> deleteTask(@PathVariable Long id) {
        taskService.deleteTask(id);
    return R.success();
    }

    /**
     * Query tasks with pagination
     */
    @GetMapping
    public R<Page<TaskVO>> queryTasks(TaskQueryDTO queryDTO) {
        Page<TaskVO> page = taskService.queryTasks(queryDTO);
    return R.success(page);
    }

    /**
     * Pause task
     */
    @PostMapping("/{id}/pause")
    public R<Void> pauseTask(@PathVariable Long id) {
        taskService.pauseTask(id);
    return R.success();
    }

    /**
     * Resume task
     */
    @PostMapping("/{id}/resume")
    public R<Void> resumeTask(@PathVariable Long id) {
        taskService.resumeTask(id);
    return R.success();
    }

    /**
     * Trigger immediate execution
     */
    @PostMapping("/{id}/trigger")
    public R<Void> triggerTask(@PathVariable Long id) {
        taskService.triggerTask(id);
    return R.success();
    }

    /**
     * Reschedule task with new cron expression
     */
    @PostMapping("/{id}/reschedule")
    public R<Void> rescheduleTask(@PathVariable Long id, @RequestParam String cron) {
        taskService.rescheduleTask(id, cron);
    return R.success();
    }

    /**
     * Get task statistics
     */
    @GetMapping("/statistics")
    public R<Map<String, Object>> getStatistics() {
        Map<String, Object> stats = taskService.getTaskStatistics();
    return R.success(stats);
    }

    /**
     * Get running tasks
     */
    @GetMapping("/running")
    public R<List<TaskVO>> getRunningTasks() {
        List<TaskVO> tasks = taskService.getRunningTasks();
    return R.success(tasks);
    }

    /**
     * Get task executions
     */
    @GetMapping("/{id}/executions")
    public R<Page<TaskExecutionVO>> getTaskExecutions(@PathVariable Long id,
                                                       @RequestParam(defaultValue = "1") int pageNum,
                                                       @RequestParam(defaultValue = "10") int pageSize) {
        Page<TaskExecutionVO> page = taskExecutionService.getExecutionsByTaskId(id, pageNum, pageSize);
    return R.success(page);
    }

    /**
     * Get recent task executions
     */
    @GetMapping("/{id}/executions/recent")
    public R<List<TaskExecutionVO>> getRecentExecutions(@PathVariable Long id,
                                                         @RequestParam(defaultValue = "10") int limit) {
        List<TaskExecutionVO> executions = taskExecutionService.getRecentExecutions(id, limit);
    return R.success(executions);
    }

    /**
     * Get task execution statistics
     */
    @GetMapping("/{id}/executions/stats")
    public R<Map<String, Object>> getTaskExecutionStats(@PathVariable Long id) {
        Map<String, Object> stats = taskExecutionService.getTaskExecutionStats(id);
    return R.success(stats);
    }
}
