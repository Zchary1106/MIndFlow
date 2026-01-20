package com.enterprise.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.scheduler.domain.entity.Task;
import com.enterprise.scheduler.domain.entity.TaskExecution;
import com.enterprise.scheduler.domain.vo.TaskExecutionVO;
import com.enterprise.scheduler.mapper.TaskExecutionMapper;
import com.enterprise.scheduler.mapper.TaskMapper;
import com.enterprise.scheduler.service.TaskExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Task Execution Service Implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskExecutionServiceImpl implements TaskExecutionService {

    private final TaskExecutionMapper taskExecutionMapper;
    private final TaskMapper taskMapper;

    @Override
    public TaskExecutionVO getExecutionById(Long id) {
        TaskExecution execution = taskExecutionMapper.selectById(id);
        if (execution == null) {
            throw new BusinessException("Execution not found: " + id);
        }
        return convertToVO(execution);
    }

    @Override
    public Page<TaskExecutionVO> getExecutionsByTaskId(Long taskId, int pageNum, int pageSize) {
        Page<TaskExecution> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<TaskExecution> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskExecution::getTaskId, taskId);
        wrapper.orderByDesc(TaskExecution::getCreatedAt);

        Page<TaskExecution> result = taskExecutionMapper.selectPage(page, wrapper);

        Page<TaskExecutionVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList()));

        return voPage;
    }

    @Override
    public List<TaskExecutionVO> getRecentExecutions(Long taskId, int limit) {
        List<TaskExecution> executions = taskExecutionMapper.findRecentByTaskId(taskId, limit);
        return executions.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<TaskExecutionVO> getRunningExecutions() {
        List<TaskExecution> executions = taskExecutionMapper.findRunning();
        return executions.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public Page<TaskExecutionVO> getExecutionsByTimeRange(LocalDateTime startTime,
                                                           LocalDateTime endTime,
                                                           int pageNum, int pageSize) {
        Page<TaskExecution> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<TaskExecution> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(TaskExecution::getStartTime, startTime);
        wrapper.le(TaskExecution::getStartTime, endTime);
        wrapper.orderByDesc(TaskExecution::getStartTime);

        Page<TaskExecution> result = taskExecutionMapper.selectPage(page, wrapper);

        Page<TaskExecutionVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList()));

        return voPage;
    }

    @Override
    public Map<String, Object> getExecutionStatistics(LocalDateTime startTime) {
        return taskExecutionMapper.getStatistics(startTime);
    }

    @Override
    public Map<String, Object> getTaskExecutionStats(Long taskId) {
        Map<String, Object> stats = new HashMap<>();

        List<Map<String, Object>> statusCounts = taskExecutionMapper.countByStatusForTask(taskId);
        int total = 0, success = 0, failed = 0, running = 0;

        for (Map<String, Object> row : statusCounts) {
            String status = (String) row.get("status");
            int count = ((Number) row.get("count")).intValue();
            total += count;
            switch (status) {
                case "SUCCESS" -> success = count;
                case "FAILED" -> failed = count;
                case "RUNNING" -> running = count;
            }
        }

        stats.put("total", total);
        stats.put("success", success);
        stats.put("failed", failed);
        stats.put("running", running);
        stats.put("successRate", total > 0 ? (double) success / total * 100 : 0);

        Double avgDuration = taskExecutionMapper.getAverageDuration(taskId);
        stats.put("averageDuration", avgDuration != null ? avgDuration : 0);

        return stats;
    }

    @Override
    @Transactional
    public int cleanupOldExecutions(int daysToKeep) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(daysToKeep);
        int deleted = taskExecutionMapper.deleteOldExecutions(cutoff);
        log.info("Cleaned up {} old execution records (older than {} days)", deleted, daysToKeep);
        return deleted;
    }

    @Override
    @Transactional
    public TaskExecution createExecution(Long taskId) {
        TaskExecution execution = new TaskExecution();
        execution.setTaskId(taskId);
        execution.setStatus("RUNNING");
        execution.setStartTime(LocalDateTime.now());
        execution.setExecutorInstance(getInstanceId());
        execution.setCreatedAt(LocalDateTime.now());

        taskExecutionMapper.insert(execution);
        return execution;
    }

    @Override
    @Transactional
    public void updateExecution(TaskExecution execution) {
        taskExecutionMapper.updateById(execution);
    }

    @Override
    @Transactional
    public void updateExecutionStatus(Long executionId, String status, String result) {
        TaskExecution execution = taskExecutionMapper.selectById(executionId);
        if (execution != null) {
            execution.setStatus(status);
            execution.setResult(result);
            execution.setEndTime(LocalDateTime.now());
            
            // Calculate duration
            if (execution.getStartTime() != null) {
                long durationMs = java.time.Duration.between(execution.getStartTime(), execution.getEndTime()).toMillis();
                execution.setDurationMs((int) durationMs);
            }
            
            taskExecutionMapper.updateById(execution);
        }
    }

    private TaskExecutionVO convertToVO(TaskExecution execution) {
        TaskExecutionVO vo = new TaskExecutionVO();
        BeanUtils.copyProperties(execution, vo);

        // Get task name
        Task task = taskMapper.selectById(execution.getTaskId());
        if (task != null) {
            vo.setTaskName(task.getName());
        }

        // Format duration
        if (execution.getDurationMs() != null) {
            vo.setDurationFormatted(formatDuration(execution.getDurationMs()));
        }

        return vo;
    }

    private String formatDuration(int ms) {
        if (ms < 1000) {
            return ms + "ms";
        }
        int seconds = ms / 1000;
        if (seconds < 60) {
            return seconds + "s";
        }
        int minutes = seconds / 60;
        seconds = seconds % 60;
        if (minutes < 60) {
            return String.format("%dm %ds", minutes, seconds);
        }
        int hours = minutes / 60;
        minutes = minutes % 60;
        return String.format("%dh %dm %ds", hours, minutes, seconds);
    }

    private String getInstanceId() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
