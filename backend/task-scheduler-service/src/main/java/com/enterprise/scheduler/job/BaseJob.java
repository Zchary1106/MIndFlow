package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.enterprise.scheduler.domain.entity.TaskExecution;
import com.enterprise.scheduler.mapper.TaskExecutionMapper;
import com.enterprise.scheduler.mapper.TaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.time.LocalDateTime;

/**
 * Abstract base job class for all scheduled tasks
 */
@Slf4j
@Component
public abstract class BaseJob implements Job {

    @Autowired
    protected TaskMapper taskMapper;

    @Autowired
    protected TaskExecutionMapper taskExecutionMapper;

    /**
     * Execute the actual job logic
     * @param task The task entity
     * @param dataMap Job data map containing additional parameters
     * @return Execution result message
     * @throws Exception If execution fails
     */
    protected abstract String doExecute(Task task, JobDataMap dataMap) throws Exception;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap dataMap = context.getMergedJobDataMap();
        Long taskId = dataMap.getLong("taskId");

        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            log.error("Task not found: {}", taskId);
            return;
        }

        // Create execution record
        TaskExecution execution = new TaskExecution();
        execution.setTaskId(taskId);
        execution.setStatus("RUNNING");
        execution.setStartTime(LocalDateTime.now());
        execution.setExecutorInstance(getInstanceId());
        taskExecutionMapper.insert(execution);

        // Update task status
        taskMapper.updateStatus(taskId, "RUNNING");

        try {
            log.info("Executing task: {} (ID: {})", task.getName(), taskId);

            // Execute the actual job
            String result = doExecute(task, dataMap);

            // Update execution record on success
            execution.setStatus("SUCCESS");
            execution.setEndTime(LocalDateTime.now());
            execution.setDurationMs((int) java.time.Duration.between(
                    execution.getStartTime(), execution.getEndTime()).toMillis());
            execution.setResult(result);
            taskExecutionMapper.updateById(execution);

            // Update task status and reset retry count
            taskMapper.updateStatus(taskId, "SUCCESS");
            taskMapper.resetRetryCount(taskId);

            log.info("Task completed successfully: {} (ID: {})", task.getName(), taskId);

        } catch (Exception e) {
            log.error("Task execution failed: {} (ID: {})", task.getName(), taskId, e);

            // Update execution record on failure
            execution.setStatus("FAILED");
            execution.setEndTime(LocalDateTime.now());
            execution.setDurationMs((int) java.time.Duration.between(
                    execution.getStartTime(), execution.getEndTime()).toMillis());
            execution.setErrorMessage(e.getMessage());
            execution.setStackTrace(getStackTrace(e));
            taskExecutionMapper.updateById(execution);

            // Handle retry logic
            if (task.getRetryCount() < task.getMaxRetries()) {
                taskMapper.incrementRetryCount(taskId);
                taskMapper.updateStatus(taskId, "PENDING");
                log.info("Task will be retried: {} (Retry {}/{})",
                        task.getName(), task.getRetryCount() + 1, task.getMaxRetries());
            } else {
                taskMapper.updateStatus(taskId, "FAILED");
                log.error("Task failed after max retries: {}", task.getName());
            }

            throw new JobExecutionException(e);
        }
    }

    private String getInstanceId() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String getStackTrace(Exception e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append(element.toString()).append("\n");
            if (sb.length() > 2000) {
                sb.append("...(truncated)");
                break;
            }
        }
        return sb.toString();
    }
}
