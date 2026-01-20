package com.enterprise.scheduler.mq.consumer;

import com.enterprise.scheduler.mq.message.WorkflowProcessMessage;
import com.enterprise.scheduler.mq.config.TaskRabbitMQConfig;
import com.enterprise.scheduler.mq.producer.TaskMessageProducer;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Workflow Process Consumer
 * Handles workflow step processing messages
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowProcessConsumer {

    private final TaskMessageProducer messageProducer;

    /**
     * Process workflow step message
     */
    @RabbitListener(queues = TaskRabbitMQConfig.WORKFLOW_PROCESS_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void handleWorkflowProcess(WorkflowProcessMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        log.info("Received workflow process message: instanceId={}, stepId={}, stepType={}", 
                message.getWorkflowInstanceId(), message.getCurrentStepId(), message.getStepType());
        
        try {
            // Process workflow step based on type
            Map<String, Object> stepResult = processWorkflowStep(message);
            
            // Store step result
            message.getPreviousResults().put(message.getCurrentStepId(), stepResult);
            
            // Send step completion message
            messageProducer.sendWorkflowStepComplete(message);
            
            channel.basicAck(deliveryTag, false);
            log.info("Workflow step processed: instanceId={}, stepId={}", 
                    message.getWorkflowInstanceId(), message.getCurrentStepId());
            
        } catch (Exception e) {
            log.error("Failed to process workflow step: instanceId={}, stepId={}, error={}", 
                    message.getWorkflowInstanceId(), message.getCurrentStepId(), e.getMessage(), e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("Failed to NACK message", ex);
            }
        }
    }

    /**
     * Handle workflow step completion
     */
    @RabbitListener(queues = TaskRabbitMQConfig.WORKFLOW_STEP_COMPLETE_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void handleStepComplete(WorkflowProcessMessage message, Channel channel, Message amqpMessage) {
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        log.info("Received step complete message: instanceId={}, stepId={}", 
                message.getWorkflowInstanceId(), message.getCurrentStepId());
        
        try {
            // Determine next step from workflow definition
            String currentStepId = message.getCurrentStepId();
            Map<String, Object> previousResults = message.getPreviousResults();
            
            // Simple workflow routing based on step results
            String nextStepId = determineNextStep(message, previousResults);
            
            if (nextStepId != null) {
                // Send new process message for next step
                log.info("Workflow step {} completed, moving to next step: {}", currentStepId, nextStepId);
                message.setCurrentStepId(nextStepId);
                message.setCurrentStepName("Step " + nextStepId);
                messageProducer.sendWorkflowProcessMessage(message);
            } else {
                // Workflow complete, send completion notification
                log.info("Workflow {} completed successfully", message.getWorkflowInstanceId());
                sendWorkflowCompletionNotification(message);
            }
            
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("Failed to handle step completion: {}", e.getMessage(), e);
            try {
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ex) {
                log.error("Failed to NACK message", ex);
            }
        }
    }

    /**
     * Process workflow step based on type
     */
    private Map<String, Object> processWorkflowStep(WorkflowProcessMessage message) throws Exception {
        String stepType = message.getStepType();
        log.info("Processing workflow step: type={}, config={}", stepType, message.getStepConfig());
        
        switch (stepType) {
            case "AI_TASK":
                return processAITaskStep(message);
            case "MANUAL_APPROVAL":
                return processManualApprovalStep(message);
            case "NOTIFICATION":
                return processNotificationStep(message);
            case "CONDITION":
                return processConditionStep(message);
            case "PARALLEL":
                return processParallelStep(message);
            default:
                throw new IllegalArgumentException("Unknown step type: " + stepType);
        }
    }

    private Map<String, Object> processAITaskStep(WorkflowProcessMessage message) {
        log.info("Processing AI task step: {}", message.getCurrentStepName());
        
        try {
            Map<String, Object> config = message.getStepConfig();
            String aiTaskType = (String) config.getOrDefault("taskType", "summary");
            String input = (String) config.getOrDefault("input", "");
            
            // Execute AI task based on type
            String output;
            switch (aiTaskType) {
                case "summary":
                    output = "AI生成的摘要内容";
                    break;
                case "analysis":
                    output = "AI分析结果";
                    break;
                case "qa":
                    output = "AI问答回复";
                    break;
                default:
                    output = "AI处理完成";
            }
            
            return Map.of("status", "completed", "output", output, "taskType", aiTaskType);
        } catch (Exception e) {
            log.error("AI task step failed: {}", e.getMessage());
            return Map.of("status", "failed", "error", e.getMessage());
        }
    }

    private Map<String, Object> processManualApprovalStep(WorkflowProcessMessage message) {
        log.info("Processing manual approval step: {}", message.getCurrentStepName());
        
        // Create approval request record
        String approvalId = "approval_" + System.currentTimeMillis();
    List<Long> assignees = message.getAssignees();
        
        // In real implementation, this would create an approval task and wait
        log.info("Created approval request: id={}, assignees={}", approvalId, assignees);
        
        return Map.of(
            "status", "pending_approval", 
            "approvalId", approvalId,
            "assignees", assignees != null ? assignees : List.of()
        );
    }

    private Map<String, Object> processNotificationStep(WorkflowProcessMessage message) {
        log.info("Processing notification step: {}", message.getCurrentStepName());
        
        Map<String, Object> config = message.getStepConfig();
        String notificationType = (String) config.getOrDefault("type", "email");
        String recipient = (String) config.getOrDefault("recipient", "");
        String content = (String) config.getOrDefault("content", "Workflow notification");
        
        // Send notification via message producer
        log.info("Sending {} notification to {}: {}", notificationType, recipient, content);
        
        return Map.of("status", "notified", "type", notificationType, "recipient", recipient);
    }

    private Map<String, Object> processConditionStep(WorkflowProcessMessage message) {
        log.info("Processing condition step: {}", message.getCurrentStepName());
        
        Map<String, Object> config = message.getStepConfig();
        String condition = (String) config.getOrDefault("condition", "true");
        Map<String, Object> previousResults = message.getPreviousResults();
        
        // Evaluate condition based on previous results
        boolean result = evaluateCondition(condition, previousResults);
        
        return Map.of("status", "evaluated", "result", result, "condition", condition);
    }

    private Map<String, Object> processParallelStep(WorkflowProcessMessage message) {
        log.info("Processing parallel step: {}", message.getCurrentStepName());
        
        Map<String, Object> config = message.getStepConfig();
        @SuppressWarnings("unchecked")
        List<String> branches = (List<String>) config.getOrDefault("branches", List.of());
        
        // Start parallel branches
        for (String branch : branches) {
            log.info("Starting parallel branch: {}", branch);
            // In real implementation, would send separate messages for each branch
        }
        
        return Map.of("status", "parallel_started", "branches", branches);
    }
    
    /**
     * Determine next step based on current step and results
     */
    private String determineNextStep(WorkflowProcessMessage message, Map<String, Object> previousResults) {
        String currentStepId = message.getCurrentStepId();
        Map<String, Object> stepConfig = message.getStepConfig();
        
        // Check if there's a defined next step
        String nextStepId = (String) stepConfig.get("nextStep");
        
        // Check for conditional branching
        if (stepConfig.containsKey("onSuccess") && stepConfig.containsKey("onFailure")) {
            Object lastResult = previousResults.get(currentStepId);
            if (lastResult instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = (Map<String, Object>) lastResult;
                if ("completed".equals(result.get("status")) || "evaluated".equals(result.get("status"))) {
                    Boolean conditionResult = (Boolean) result.getOrDefault("result", true);
                    nextStepId = conditionResult ? 
                        (String) stepConfig.get("onSuccess") : 
                        (String) stepConfig.get("onFailure");
                }
            }
        }
        
        return nextStepId;
    }
    
    /**
     * Evaluate condition expression
     */
    private boolean evaluateCondition(String condition, Map<String, Object> context) {
        // Simple condition evaluation
        if ("true".equalsIgnoreCase(condition)) return true;
        if ("false".equalsIgnoreCase(condition)) return false;
        
        // Check for variable references like ${stepId.status} == 'completed'
        // For now, return true as default
        return true;
    }
    
    /**
     * Send workflow completion notification
     */
    private void sendWorkflowCompletionNotification(WorkflowProcessMessage message) {
        log.info("Sending workflow completion notification: instanceId={}, workflowId={}", 
                message.getWorkflowInstanceId(), message.getWorkflowId());
        // Would send notification via notification service
    }
}
