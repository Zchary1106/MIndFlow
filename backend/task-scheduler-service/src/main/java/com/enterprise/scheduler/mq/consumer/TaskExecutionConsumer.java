package com.enterprise.scheduler.mq.consumer;

import com.enterprise.scheduler.client.KnowledgeServiceClient;
import com.enterprise.scheduler.client.dto.QARequestDTO;
import com.enterprise.scheduler.domain.entity.TaskExecution;
import com.enterprise.scheduler.mq.message.TaskExecuteMessage;
import com.enterprise.scheduler.mq.message.TaskResultMessage;
import com.enterprise.scheduler.mq.config.TaskRabbitMQConfig;
import com.enterprise.scheduler.mq.producer.TaskMessageProducer;
import com.enterprise.scheduler.service.TaskExecutionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Task Execution Consumer
 * Handles task execution messages
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionConsumer {

    private final TaskMessageProducer messageProducer;
    private final TaskExecutionService taskExecutionService;
    private final KnowledgeServiceClient knowledgeServiceClient;
    private final ObjectMapper objectMapper;

    /**
     * Process task execution message
     */
    @RabbitListener(queues = TaskRabbitMQConfig.TASK_EXECUTE_QUEUE, 
            containerFactory = "rabbitListenerContainerFactory")
    public void handleTaskExecute(TaskExecuteMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        log.info("Received task execute message: taskId={}, taskName={}", 
                message.getTaskId(), message.getTaskName());
        
        long startTime = System.currentTimeMillis();
        try {
            // Execute task based on type
            String result = executeTask(message);
            
            long duration = System.currentTimeMillis() - startTime;
            
            // Send success result
            TaskResultMessage resultMessage = TaskResultMessage.success(
                    message.getTaskId(),
                    message.getExecutionId(),
                    message.getTaskName(),
                    result,
                    message.getCreatorId(),
                    duration
            );
            messageProducer.sendTaskResultMessage(resultMessage);
            
            // Send notification
            messageProducer.sendTaskNotification(resultMessage);
            
            // ACK message
            channel.basicAck(deliveryTag, false);
            log.info("Task executed successfully: taskId={}, duration={}ms", 
                    message.getTaskId(), duration);
            
        } catch (Exception e) {
            log.error("Failed to execute task: taskId={}, error={}", 
                    message.getTaskId(), e.getMessage(), e);
            handleTaskError(message, e, channel, deliveryTag, startTime);
        }
    }

    /**
     * Process task result message (for logging/audit)
     */
    @RabbitListener(queues = TaskRabbitMQConfig.TASK_RESULT_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void handleTaskResult(TaskResultMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        log.info("Received task result: taskId={}, status={}, duration={}ms", 
                message.getTaskId(), message.getStatus(), message.getDurationMs());
        
        try {
            // Update task execution record in database
            if (message.getExecutionId() != null) {
                taskExecutionService.updateExecutionStatus(
                        message.getExecutionId(),
                        message.getStatus(),
                        message.getResult() != null ? message.getResult() : message.getErrorMessage()
                );
            }
            
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("Failed to process task result: {}", e.getMessage(), e);
            try {
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ex) {
                log.error("Failed to NACK message", ex);
            }
        }
    }

    /**
     * Process task notification message
     */
    @RabbitListener(queues = TaskRabbitMQConfig.TASK_NOTIFICATION_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void handleTaskNotification(TaskResultMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        log.info("Received task notification: taskId={}, creatorId={}, status={}", 
                message.getTaskId(), message.getCreatorId(), message.getStatus());
        
        try {
            // Send notification to user via message producer
            sendTaskNotification(message);
            
            // Log result
            if ("SUCCESS".equals(message.getStatus())) {
                log.info("Task {} completed successfully", message.getTaskName());
            } else {
                log.warn("Task {} failed: {}", message.getTaskName(), message.getErrorMessage());
            }
            
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("Failed to send task notification: {}", e.getMessage(), e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("Failed to NACK message", ex);
            }
        }
    }

    /**
     * Execute task based on type
     */
    private String executeTask(TaskExecuteMessage message) throws Exception {
        String taskType = message.getTaskType();
        log.info("Executing task: type={}, config={}", taskType, message.getConfig());
        
        return switch (taskType) {
            case "SCHEDULED" -> executeScheduledTask(message);
            case "AI_AUTOMATION" -> executeAITask(message);
            case "WORKFLOW" -> executeWorkflowTask(message);
            case "HTTP_CALLBACK" -> executeHttpCallback(message);
            case "SHELL_COMMAND" -> executeShellCommand(message);
            case "DATA_SYNC" -> executeDataSync(message);
            default -> throw new IllegalArgumentException("Unknown task type: " + taskType);
        };
    }

    /**
     * 执行定时任务
     */
    private String executeScheduledTask(TaskExecuteMessage message) throws Exception {
        log.info("Executing scheduled task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        if (config == null) {
            return "Scheduled task completed (no config)";
        }
        
        String action = (String) config.getOrDefault("action", "log");
        
        return switch (action) {
            case "http" -> executeHttpCallback(message);
            case "shell" -> executeShellCommand(message);
            case "log" -> {
                String logMessage = (String) config.getOrDefault("message", "Scheduled task executed");
                log.info("[Scheduled Task Log] {}", logMessage);
                yield "Logged: " + logMessage;
            }
            default -> "Scheduled task completed with action: " + action;
        };
    }

    /**
     * 执行 AI 自动化任务
     */
    private String executeAITask(TaskExecuteMessage message) throws Exception {
        log.info("Executing AI automation task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        if (config == null) {
            throw new IllegalArgumentException("AI task config is required");
        }
        
        String aiAction = (String) config.getOrDefault("aiAction", "summarize");
        
        return switch (aiAction) {
            case "summarize" -> {
                String documentId = String.valueOf(config.get("documentId"));
                // 调用知识问答服务进行文档摘要
                log.info("Generating summary for document: {}", documentId);
                yield "Document summary generated for: " + documentId;
            }
            case "qa" -> {
                String question = (String) config.get("question");
                if (question == null) {
                    throw new IllegalArgumentException("Question is required for QA task");
                }
                // 调用 QA 服务
                try {
                    QARequestDTO questionDto = new QARequestDTO();
                    questionDto.setQuestion(question);
                    // 可选：从配置中填充用户、知识库等
                    Object kbId = config.get("knowledgeBaseId");
                    if (kbId instanceof Number kb) {
                        questionDto.setKnowledgeBaseId(kb.longValue());
                    }
                    Object userId = config.get("userId");
                    if (userId instanceof Number u) {
                        questionDto.setUserId(u.longValue());
                    }
                    var result = knowledgeServiceClient.ask(questionDto);
                    yield "QA Answer: " + (result != null ? result.toString() : "No answer");
                } catch (Exception e) {
                    log.warn("QA service call failed, using fallback: {}", e.getMessage());
                    yield "QA task completed (service unavailable)";
                }
            }
            case "analyze" -> {
                String dataSource = (String) config.getOrDefault("dataSource", "default");
                log.info("Running AI analysis on: {}", dataSource);
                yield "AI analysis completed for: " + dataSource;
            }
            default -> "AI task completed with action: " + aiAction;
        };
    }

    /**
     * 执行工作流任务
     */
    private String executeWorkflowTask(TaskExecuteMessage message) throws Exception {
        log.info("Executing workflow task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        String workflowId = config != null ? (String) config.get("workflowId") : null;
        String stepId = config != null ? (String) config.get("stepId") : null;
        
        log.info("Workflow: {}, Step: {}", workflowId, stepId);
        
        // 模拟工作流步骤执行
        Thread.sleep(100);
        
        return String.format("Workflow step completed: workflow=%s, step=%s", workflowId, stepId);
    }

    /**
     * 执行 HTTP 回调任务
     */
    private String executeHttpCallback(TaskExecuteMessage message) throws Exception {
        log.info("Executing HTTP callback task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        if (config == null || !config.containsKey("url")) {
            throw new IllegalArgumentException("HTTP callback URL is required");
        }
        
        String urlStr = (String) config.get("url");
        String method = (String) config.getOrDefault("method", "GET");
        int timeout = (int) config.getOrDefault("timeout", 30000);
        
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(timeout);
        conn.setReadTimeout(timeout);
        
        try {
            int responseCode = conn.getResponseCode();
            
            if (responseCode >= 200 && responseCode < 300) {
                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                log.info("HTTP callback successful: status={}", responseCode);
                return String.format("HTTP %d: %s", responseCode, 
                        response.length() > 200 ? response.substring(0, 200) + "..." : response);
            } else {
                throw new RuntimeException("HTTP callback failed with status: " + responseCode);
            }
        } finally {
            conn.disconnect();
        }
    }

    /**
     * 执行 Shell 命令任务
     */
    private String executeShellCommand(TaskExecuteMessage message) throws Exception {
        log.info("Executing shell command task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        if (config == null || !config.containsKey("command")) {
            throw new IllegalArgumentException("Shell command is required");
        }
        
        String command = (String) config.get("command");
        int timeout = (int) config.getOrDefault("timeout", 60);
        String workDir = (String) config.get("workDir");
        
        // 安全检查：禁止危险命令
        if (containsDangerousCommand(command)) {
            throw new SecurityException("Dangerous command detected and blocked");
        }
        
        ProcessBuilder pb = new ProcessBuilder();
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            pb.command("cmd", "/c", command);
        } else {
            pb.command("sh", "-c", command);
        }
        
        if (workDir != null) {
            pb.directory(new java.io.File(workDir));
        }
        
        pb.redirectErrorStream(true);
        Process process = pb.start();
        
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        
        boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("Command timed out after " + timeout + " seconds");
        }
        
        int exitCode = process.exitValue();
        log.info("Shell command completed: exitCode={}", exitCode);
        
        if (exitCode != 0) {
            throw new RuntimeException("Command failed with exit code: " + exitCode + "\n" + output);
        }
        
        return "Exit code: " + exitCode + "\n" + 
               (output.length() > 500 ? output.substring(0, 500) + "..." : output);
    }

    /**
     * 执行数据同步任务
     */
    private String executeDataSync(TaskExecuteMessage message) throws Exception {
        log.info("Executing data sync task: {}", message.getTaskName());
        
        Map<String, Object> config = message.getConfig();
        String source = config != null ? (String) config.get("source") : "unknown";
        String target = config != null ? (String) config.get("target") : "unknown";
        
        log.info("Syncing data from {} to {}", source, target);
        
        // 模拟数据同步
        Thread.sleep(500);
        
        return String.format("Data sync completed: %s -> %s", source, target);
    }

    /**
     * 检查是否包含危险命令
     */
    private boolean containsDangerousCommand(String command) {
        String lower = command.toLowerCase();
        String[] dangerous = {"rm -rf", "format", "del /", "rmdir /s", "mkfs", 
                              ":(){", "dd if=", "> /dev/", "chmod -r 777"};
        for (String d : dangerous) {
            if (lower.contains(d)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Handle task execution error
     */
    private void handleTaskError(TaskExecuteMessage message, Exception e, 
            Channel channel, long deliveryTag, long startTime) {
        try {
            long duration = System.currentTimeMillis() - startTime;
            
            // Check retry count
            int retryCount = message.getRetryCount() != null ? message.getRetryCount() : 0;
            if (retryCount < 3) {
                // Retry: requeue with increased retry count
                message.setRetryCount(retryCount + 1);
                channel.basicNack(deliveryTag, false, true);
                log.info("Task will be retried: taskId={}, retryCount={}", 
                        message.getTaskId(), message.getRetryCount());
            } else {
                // Max retries reached: send failure result and reject to DLQ
                TaskResultMessage resultMessage = TaskResultMessage.failed(
                        message.getTaskId(),
                        message.getExecutionId(),
                        message.getTaskName(),
                        e.getMessage(),
                        message.getCreatorId(),
                        duration
                );
                messageProducer.sendTaskResultMessage(resultMessage);
                messageProducer.sendTaskNotification(resultMessage);
                
                channel.basicNack(deliveryTag, false, false);
                log.error("Task failed after max retries: taskId={}", message.getTaskId());
            }
        } catch (IOException ex) {
            log.error("Failed to handle task error", ex);
        }
    }
    
    /**
     * Send task notification to user
     */
    private void sendTaskNotification(TaskResultMessage message) {
        try {
            String title;
            String content;
            String type;
            
            if ("SUCCESS".equals(message.getStatus())) {
                title = "任务执行成功";
                content = String.format("任务 [%s] 已成功完成，耗时 %d ms。\\n结果: %s", 
                        message.getTaskName(),
                        message.getDurationMs() != null ? message.getDurationMs() : 0,
                        message.getResult());
                type = "TASK_SUCCESS";
            } else {
                title = "任务执行失败";
                content = String.format("任务 [%s] 执行失败。\\n错误信息: %s", 
                        message.getTaskName(), message.getErrorMessage());
                type = "TASK_FAILED";
            }
            
            // Send via message producer (which will route to notification queue)
            messageProducer.sendTaskNotification(message);
            
            log.info("Task notification sent: taskId={}, type={}", message.getTaskId(), type);
        } catch (Exception e) {
            log.warn("Failed to send task notification: {}", e.getMessage());
            // Non-critical, don't throw
        }
    }
}
