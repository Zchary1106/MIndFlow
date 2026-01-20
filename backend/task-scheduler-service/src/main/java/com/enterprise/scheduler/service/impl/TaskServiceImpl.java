package com.enterprise.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.scheduler.domain.dto.TaskDTO;
import com.enterprise.scheduler.domain.dto.TaskQueryDTO;
import com.enterprise.scheduler.domain.entity.Task;
import com.enterprise.scheduler.domain.vo.TaskVO;
import com.enterprise.scheduler.job.*;
import com.enterprise.scheduler.mapper.TaskExecutionMapper;
import com.enterprise.scheduler.mapper.TaskMapper;
import com.enterprise.scheduler.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Task Service Implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;
    private final TaskExecutionMapper taskExecutionMapper;
    private final Scheduler scheduler;

    private static final String JOB_GROUP = "ENTERPRISE_JOBS";
    private static final String TRIGGER_GROUP = "ENTERPRISE_TRIGGERS";

    @Override
    @Transactional
    public TaskVO createTask(TaskDTO taskDTO, Long creatorId) {
        // Validate cron expression for scheduled tasks
        if ("SCHEDULED".equals(taskDTO.getType()) && StringUtils.hasText(taskDTO.getSchedule())) {
            validateCronExpression(taskDTO.getSchedule());
        }

        Task task = new Task();
        BeanUtils.copyProperties(taskDTO, task);
        task.setCreatorId(creatorId);
        task.setStatus("PENDING");
        task.setRetryCount(0);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());

        // Calculate next execution time
        if (StringUtils.hasText(task.getSchedule())) {
            task.setNextExecutionTime(calculateNextExecutionTime(task.getSchedule()));
        }

        taskMapper.insert(task);
        log.info("Created task: {} (ID: {})", task.getName(), task.getId());

        // Schedule task if it's a scheduled type
        if ("SCHEDULED".equals(task.getType()) && StringUtils.hasText(task.getSchedule())) {
            scheduleTask(task);
        }

        return convertToVO(task);
    }

    @Override
    @Transactional
    public TaskVO updateTask(Long id, TaskDTO taskDTO) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }

        // Validate cron expression
        if (StringUtils.hasText(taskDTO.getSchedule())) {
            validateCronExpression(taskDTO.getSchedule());
        }

        // Unschedule old job if schedule changed
        boolean scheduleChanged = !Objects.equals(task.getSchedule(), taskDTO.getSchedule());
        if (scheduleChanged) {
            unscheduleTask(id);
        }

        BeanUtils.copyProperties(taskDTO, task, "id", "creatorId", "createdAt", "retryCount");
        task.setUpdatedAt(LocalDateTime.now());

        // Recalculate next execution time
        if (StringUtils.hasText(task.getSchedule())) {
            task.setNextExecutionTime(calculateNextExecutionTime(task.getSchedule()));
        }

        taskMapper.updateById(task);
        log.info("Updated task: {} (ID: {})", task.getName(), task.getId());

        // Reschedule if schedule changed
        if (scheduleChanged && "SCHEDULED".equals(task.getType()) && StringUtils.hasText(task.getSchedule())) {
            scheduleTask(task);
        }

        return convertToVO(task);
    }

    @Override
    public TaskVO getTaskById(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }
        return convertToVO(task);
    }

    @Override
    @Transactional
    public void deleteTask(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }

        // Unschedule from Quartz
        unscheduleTask(id);

        // Delete task
        taskMapper.deleteById(id);
        log.info("Deleted task: {} (ID: {})", task.getName(), id);
    }

    @Override
    public Page<TaskVO> queryTasks(TaskQueryDTO queryDTO) {
        Page<Task> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());

        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getName())) {
            wrapper.like(Task::getName, queryDTO.getName());
        }
        if (StringUtils.hasText(queryDTO.getType())) {
            wrapper.eq(Task::getType, queryDTO.getType());
        }
        if (StringUtils.hasText(queryDTO.getStatus())) {
            wrapper.eq(Task::getStatus, queryDTO.getStatus());
        }
        if (queryDTO.getCreatorId() != null) {
            wrapper.eq(Task::getCreatorId, queryDTO.getCreatorId());
        }

        // Sort
        if ("ASC".equalsIgnoreCase(queryDTO.getSortOrder())) {
            wrapper.orderByAsc(Task::getCreatedAt);
        } else {
            wrapper.orderByDesc(Task::getCreatedAt);
        }

        Page<Task> result = taskMapper.selectPage(page, wrapper);

        Page<TaskVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList()));

        return voPage;
    }

    @Override
    @Transactional
    public void pauseTask(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }

        try {
            JobKey jobKey = JobKey.jobKey("task_" + id, JOB_GROUP);
            scheduler.pauseJob(jobKey);
            taskMapper.updateStatus(id, "PAUSED");
            log.info("Paused task: {} (ID: {})", task.getName(), id);
        } catch (SchedulerException e) {
            log.error("Failed to pause task: {}", id, e);
            throw new BusinessException("Failed to pause task: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void resumeTask(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }

        try {
            JobKey jobKey = JobKey.jobKey("task_" + id, JOB_GROUP);
            scheduler.resumeJob(jobKey);
            taskMapper.updateStatus(id, "PENDING");
            log.info("Resumed task: {} (ID: {})", task.getName(), id);
        } catch (SchedulerException e) {
            log.error("Failed to resume task: {}", id, e);
            throw new BusinessException("Failed to resume task: " + e.getMessage());
        }
    }

    @Override
    public void triggerTask(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("Task not found: " + id);
        }

        try {
            JobKey jobKey = JobKey.jobKey("task_" + id, JOB_GROUP);
            if (scheduler.checkExists(jobKey)) {
                scheduler.triggerJob(jobKey);
            } else {
                // Create a one-time job
                scheduleImmediateExecution(task);
            }
            log.info("Triggered task: {} (ID: {})", task.getName(), id);
        } catch (SchedulerException e) {
            log.error("Failed to trigger task: {}", id, e);
            throw new BusinessException("Failed to trigger task: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> getTaskStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // Count by status
        LambdaQueryWrapper<Task> pendingWrapper = new LambdaQueryWrapper<>();
        pendingWrapper.eq(Task::getStatus, "PENDING");
        stats.put("pending", taskMapper.selectCount(pendingWrapper));

        LambdaQueryWrapper<Task> runningWrapper = new LambdaQueryWrapper<>();
        runningWrapper.eq(Task::getStatus, "RUNNING");
        stats.put("running", taskMapper.selectCount(runningWrapper));

        LambdaQueryWrapper<Task> successWrapper = new LambdaQueryWrapper<>();
        successWrapper.eq(Task::getStatus, "SUCCESS");
        stats.put("success", taskMapper.selectCount(successWrapper));

        LambdaQueryWrapper<Task> failedWrapper = new LambdaQueryWrapper<>();
        failedWrapper.eq(Task::getStatus, "FAILED");
        stats.put("failed", taskMapper.selectCount(failedWrapper));

        LambdaQueryWrapper<Task> pausedWrapper = new LambdaQueryWrapper<>();
        pausedWrapper.eq(Task::getStatus, "PAUSED");
        stats.put("paused", taskMapper.selectCount(pausedWrapper));

        stats.put("total", taskMapper.selectCount(null));

        return stats;
    }

    @Override
    public List<TaskVO> getRunningTasks() {
        List<Task> tasks = taskMapper.findByStatus("RUNNING");
        return tasks.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public void scheduleTask(Task task) {
        try {
            Class<? extends Job> jobClass = getJobClass(task);

            JobDetail jobDetail = JobBuilder.newJob(jobClass)
                    .withIdentity("task_" + task.getId(), JOB_GROUP)
                    .usingJobData("taskId", task.getId())
                    .storeDurably()
                    .build();

            CronTrigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity("trigger_" + task.getId(), TRIGGER_GROUP)
                    .withSchedule(CronScheduleBuilder.cronSchedule(task.getSchedule())
                            .withMisfireHandlingInstructionFireAndProceed())
                    .build();

            scheduler.scheduleJob(jobDetail, trigger);
            log.info("Scheduled task: {} with cron: {}", task.getName(), task.getSchedule());

        } catch (SchedulerException e) {
            log.error("Failed to schedule task: {}", task.getId(), e);
            throw new BusinessException("Failed to schedule task: " + e.getMessage());
        }
    }

    @Override
    public void unscheduleTask(Long taskId) {
        try {
            JobKey jobKey = JobKey.jobKey("task_" + taskId, JOB_GROUP);
            TriggerKey triggerKey = TriggerKey.triggerKey("trigger_" + taskId, TRIGGER_GROUP);

            scheduler.unscheduleJob(triggerKey);
            scheduler.deleteJob(jobKey);
            log.info("Unscheduled task: {}", taskId);

        } catch (SchedulerException e) {
            log.error("Failed to unschedule task: {}", taskId, e);
            // Don't throw - job might not exist
        }
    }

    @Override
    public void rescheduleTask(Long taskId, String newCron) {
        validateCronExpression(newCron);

        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("Task not found: " + taskId);
        }

        try {
            TriggerKey triggerKey = TriggerKey.triggerKey("trigger_" + taskId, TRIGGER_GROUP);

            CronTrigger newTrigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerKey)
                    .withSchedule(CronScheduleBuilder.cronSchedule(newCron)
                            .withMisfireHandlingInstructionFireAndProceed())
                    .build();

            scheduler.rescheduleJob(triggerKey, newTrigger);

            // Update task
            task.setSchedule(newCron);
            task.setNextExecutionTime(calculateNextExecutionTime(newCron));
            taskMapper.updateById(task);

            log.info("Rescheduled task: {} with new cron: {}", taskId, newCron);

        } catch (SchedulerException e) {
            log.error("Failed to reschedule task: {}", taskId, e);
            throw new BusinessException("Failed to reschedule task: " + e.getMessage());
        }
    }

    private void scheduleImmediateExecution(Task task) throws SchedulerException {
        Class<? extends Job> jobClass = getJobClass(task);

        String uniqueId = task.getId() + "_" + System.currentTimeMillis();

        JobDetail jobDetail = JobBuilder.newJob(jobClass)
                .withIdentity("immediate_" + uniqueId, JOB_GROUP)
                .usingJobData("taskId", task.getId())
                .build();

        SimpleTrigger trigger = TriggerBuilder.newTrigger()
                .withIdentity("immediate_trigger_" + uniqueId, TRIGGER_GROUP)
                .startNow()
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withRepeatCount(0))
                .build();

        scheduler.scheduleJob(jobDetail, trigger);
    }

    private Class<? extends Job> getJobClass(Task task) {
        String config = task.getConfig();
        if (config == null) {
            return HttpCallbackJob.class; // Default
        }

        // Determine job type from config
        if (config.contains("\"url\"")) {
            return HttpCallbackJob.class;
        } else if (config.contains("\"command\"")) {
            return ShellCommandJob.class;
        } else if (config.contains("\"routingKey\"")) {
            return MessageQueueJob.class;
        } else if (config.contains("\"syncType\"")) {
            return DataSyncJob.class;
        }

        return HttpCallbackJob.class;
    }

    private void validateCronExpression(String cron) {
        try {
            CronExpression.validateExpression(cron);
        } catch (Exception e) {
            throw new BusinessException("Invalid cron expression: " + cron);
        }
    }

    private LocalDateTime calculateNextExecutionTime(String cron) {
        try {
            CronExpression cronExpression = new CronExpression(cron);
            Date nextDate = cronExpression.getNextValidTimeAfter(new Date());
            return LocalDateTime.ofInstant(nextDate.toInstant(), ZoneId.systemDefault());
        } catch (Exception e) {
            return null;
        }
    }

    private TaskVO convertToVO(Task task) {
        TaskVO vo = new TaskVO();
        BeanUtils.copyProperties(task, vo);

        vo.setJobKey("task_" + task.getId());
        vo.setTriggerKey("trigger_" + task.getId());

        // Check if scheduled
        try {
            JobKey jobKey = JobKey.jobKey("task_" + task.getId(), JOB_GROUP);
            vo.setScheduled(scheduler.checkExists(jobKey));
        } catch (SchedulerException e) {
            vo.setScheduled(false);
        }

        // Get execution stats
        List<Map<String, Object>> statusCounts = taskExecutionMapper.countByStatusForTask(task.getId());
        int total = 0, success = 0, failed = 0;
        for (Map<String, Object> row : statusCounts) {
            String status = (String) row.get("status");
            int count = ((Number) row.get("count")).intValue();
            total += count;
            if ("SUCCESS".equals(status)) success = count;
            if ("FAILED".equals(status)) failed = count;
        }
        vo.setExecutionCount(total);
        vo.setSuccessCount(success);
        vo.setFailedCount(failed);

        return vo;
    }
}
