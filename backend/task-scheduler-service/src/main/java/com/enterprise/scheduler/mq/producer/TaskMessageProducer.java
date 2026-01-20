package com.enterprise.scheduler.mq.producer;

import com.enterprise.scheduler.mq.config.TaskRabbitMQConfig;
import com.enterprise.scheduler.mq.message.TaskExecuteMessage;
import com.enterprise.scheduler.mq.message.TaskResultMessage;
import com.enterprise.scheduler.mq.message.WorkflowProcessMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Task Scheduler Message Producer
 * Sends messages to RabbitMQ for task execution and workflow processing
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Send task execution message
     * @param message Task execution message
     */
    public void sendTaskExecuteMessage(TaskExecuteMessage message) {
        log.info("Sending task execute message: taskId={}, taskName={}", 
                message.getTaskId(), message.getTaskName());
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.TASK_EXCHANGE,
                TaskRabbitMQConfig.TASK_EXECUTE_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    // Set priority
                    if (message.getPriority() != null) {
                        m.getMessageProperties().setPriority(message.getPriority());
                    }
                    return m;
                }
        );
    }

    /**
     * Send task result message
     * @param message Task result message
     */
    public void sendTaskResultMessage(TaskResultMessage message) {
        log.info("Sending task result message: taskId={}, status={}", 
                message.getTaskId(), message.getStatus());
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.TASK_EXCHANGE,
                TaskRabbitMQConfig.TASK_RESULT_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return m;
                }
        );
    }

    /**
     * Send task notification message
     * @param message Task result message for notification
     */
    public void sendTaskNotification(TaskResultMessage message) {
        log.info("Sending task notification: taskId={}, creatorId={}", 
                message.getTaskId(), message.getCreatorId());
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.TASK_EXCHANGE,
                TaskRabbitMQConfig.TASK_NOTIFICATION_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return m;
                }
        );
    }

    /**
     * Send workflow process message
     * @param message Workflow process message
     */
    public void sendWorkflowProcessMessage(WorkflowProcessMessage message) {
        log.info("Sending workflow process message: workflowInstanceId={}, stepId={}", 
                message.getWorkflowInstanceId(), message.getCurrentStepId());
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.WORKFLOW_EXCHANGE,
                TaskRabbitMQConfig.WORKFLOW_PROCESS_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return m;
                }
        );
    }

    /**
     * Send workflow step completion message
     * @param message Workflow process message with step result
     */
    public void sendWorkflowStepComplete(WorkflowProcessMessage message) {
        log.info("Sending workflow step complete: workflowInstanceId={}, stepId={}", 
                message.getWorkflowInstanceId(), message.getCurrentStepId());
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.WORKFLOW_EXCHANGE,
                TaskRabbitMQConfig.WORKFLOW_STEP_COMPLETE_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return m;
                }
        );
    }

    /**
     * Send delayed task execution message
     * @param message Task execute message
     * @param delayMs Delay in milliseconds
     */
    public void sendDelayedTaskExecuteMessage(TaskExecuteMessage message, long delayMs) {
        log.info("Sending delayed task execute message: taskId={}, delay={}ms", 
                message.getTaskId(), delayMs);
        rabbitTemplate.convertAndSend(
                TaskRabbitMQConfig.TASK_EXCHANGE,
                TaskRabbitMQConfig.TASK_EXECUTE_ROUTING_KEY,
                message,
                m -> {
                    m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    m.getMessageProperties().setDelay((int) delayMs);
                    return m;
                }
        );
    }
}
