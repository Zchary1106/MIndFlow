package com.enterprise.knowledge.mq.producer;

import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import com.enterprise.knowledge.mq.message.DocumentProcessMessage;
import com.enterprise.knowledge.mq.message.DocumentVectorMessage;
import com.enterprise.knowledge.mq.message.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Message Producer Service
 * Responsible for sending messages to RabbitMQ exchanges
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageProducer {

    private final RabbitTemplate rabbitTemplate;

    // ==================== Document Messages ====================

    /**
     * Send document processing message
     * Triggers text extraction and parsing
     */
    public void sendDocumentProcessMessage(DocumentProcessMessage message) {
        log.info("Sending document process message: documentId={}, type={}", 
                message.getDocumentId(), message.getProcessingType());
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_DOCUMENT,
                RabbitMQConfig.ROUTING_DOCUMENT_PROCESS,
                message
        );
    }

    /**
     * Send document vectorization message
     * Triggers embedding generation and Milvus storage
     */
    public void sendDocumentVectorMessage(DocumentVectorMessage message) {
        log.info("Sending document vector message: documentId={}, model={}", 
                message.getDocumentId(), message.getEmbeddingModel());
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_DOCUMENT,
                RabbitMQConfig.ROUTING_DOCUMENT_VECTOR,
                message
        );
    }

    /**
     * Convenience method to send document for full processing
     */
    public void sendDocumentForProcessing(Long documentId, String title, 
            String filePath, String fileType, Long uploaderId) {
        
        DocumentProcessMessage message = DocumentProcessMessage.create(
                documentId, title, filePath, fileType, uploaderId);
        sendDocumentProcessMessage(message);
    }

    // ==================== Task Messages ====================

    /**
     * Send task execution message
     */
    public void sendTaskExecuteMessage(Long taskId, String taskType, Object taskConfig) {
        log.info("Sending task execute message: taskId={}, type={}", taskId, taskType);
        
        var message = new java.util.HashMap<String, Object>();
        message.put("taskId", taskId);
        message.put("taskType", taskType);
        message.put("config", taskConfig);
        message.put("timestamp", System.currentTimeMillis());
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_TASK,
                RabbitMQConfig.ROUTING_TASK_EXECUTE,
                message
        );
    }

    /**
     * Send task result message
     */
    public void sendTaskResultMessage(Long taskId, String status, String result) {
        log.info("Sending task result message: taskId={}, status={}", taskId, status);
        
        var message = new java.util.HashMap<String, Object>();
        message.put("taskId", taskId);
        message.put("status", status);
        message.put("result", result);
        message.put("timestamp", System.currentTimeMillis());
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_TASK,
                RabbitMQConfig.ROUTING_TASK_RESULT,
                message
        );
    }

    // ==================== Notification Messages ====================

    /**
     * Send notification message
     */
    public void sendNotification(NotificationMessage message) {
        log.info("Sending notification: type={}, userId={}, channel={}", 
                message.getType(), message.getUserId(), message.getChannel());
        
        String routingKey = switch (message.getChannel()) {
            case "EMAIL" -> RabbitMQConfig.ROUTING_NOTIFICATION_EMAIL;
            case "WEBSOCKET" -> RabbitMQConfig.ROUTING_NOTIFICATION_WEBSOCKET;
            default -> RabbitMQConfig.ROUTING_NOTIFICATION_WEBSOCKET;
        };
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NOTIFICATION,
                routingKey,
                message
        );
    }

    /**
     * Send document ready notification
     */
    public void notifyDocumentReady(Long userId, Long documentId, String documentTitle) {
        NotificationMessage message = NotificationMessage.success(
                userId,
                "Document Ready",
                "Document '" + documentTitle + "' has been processed and is ready for Q&A."
        );
        message.setType("DOCUMENT_READY");
        message.setData(java.util.Map.of("documentId", documentId));
        sendNotification(message);
    }

    /**
     * Send task completion notification
     */
    public void notifyTaskComplete(Long userId, Long taskId, String taskName, boolean success) {
        NotificationMessage message = success 
                ? NotificationMessage.success(userId, "Task Completed", "Task '" + taskName + "' completed successfully.")
                : NotificationMessage.error(userId, "Task Failed", "Task '" + taskName + "' failed. Please check the logs.");
        
        message.setType("TASK_COMPLETE");
        message.setData(java.util.Map.of("taskId", taskId, "success", success));
        sendNotification(message);
    }

    /**
     * Send system alert notification
     */
    public void notifySystemAlert(Long userId, String title, String content, String level) {
        NotificationMessage message = NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .type("SYSTEM_ALERT")
                .userId(userId)
                .title(title)
                .content(content)
                .level(level)
                .channel("WEBSOCKET")
                .createdAt(java.time.LocalDateTime.now())
                .build();
        sendNotification(message);
    }
}
