package com.enterprise.scheduler.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.domain.R;
import com.enterprise.scheduler.domain.vo.TaskExecutionVO;
import com.enterprise.scheduler.service.TaskExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Task Execution Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/executions")
@RequiredArgsConstructor
public class ExecutionController {

    private final TaskExecutionService taskExecutionService;

    /**
     * Get execution by ID
     */
    @GetMapping("/{id}")
    public R<TaskExecutionVO> getExecution(@PathVariable Long id) {
        TaskExecutionVO execution = taskExecutionService.getExecutionById(id);
    return R.success(execution);
    }

    /**
     * Get running executions
     */
    @GetMapping("/running")
    public R<List<TaskExecutionVO>> getRunningExecutions() {
        List<TaskExecutionVO> executions = taskExecutionService.getRunningExecutions();
    return R.success(executions);
    }

    /**
     * Get executions by time range
     */
    @GetMapping("/range")
    public R<Page<TaskExecutionVO>> getExecutionsByRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Page<TaskExecutionVO> page = taskExecutionService.getExecutionsByTimeRange(
                startTime, endTime, pageNum, pageSize);
    return R.success(page);
    }

    /**
     * Get execution statistics
     */
    @GetMapping("/statistics")
    public R<Map<String, Object>> getStatistics(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime) {
        if (startTime == null) {
            startTime = LocalDateTime.now().minusDays(7);
        }
        Map<String, Object> stats = taskExecutionService.getExecutionStatistics(startTime);
    return R.success(stats);
    }

    /**
     * Cleanup old executions
     */
    @DeleteMapping("/cleanup")
    public R<Integer> cleanupOldExecutions(@RequestParam(defaultValue = "30") int daysToKeep) {
        int deleted = taskExecutionService.cleanupOldExecutions(daysToKeep);
    return R.success(deleted);
    }
}
