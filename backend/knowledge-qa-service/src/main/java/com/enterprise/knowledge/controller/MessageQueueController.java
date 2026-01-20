package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.R;
import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import com.enterprise.knowledge.mq.message.DocumentProcessMessage;
import com.enterprise.knowledge.mq.message.NotificationMessage;
import com.enterprise.knowledge.mq.producer.MessageProducer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Message Queue Controller
 * Provides endpoints for MQ monitoring and testing
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/mq")
@RequiredArgsConstructor
@Tag(name = "Message Queue", description = "RabbitMQ monitoring and management APIs")
public class MessageQueueController {

    private final RabbitTemplate rabbitTemplate;
    private final MessageProducer messageProducer;

    /**
     * Get MQ configuration info
     */
    @GetMapping("/info")
    @Operation(summary = "Get MQ info", description = "Get RabbitMQ configuration information")
    public R<Map<String, Object>> getMQInfo() {
        Map<String, Object> info = new HashMap<>();
        
        // Exchanges
        info.put("exchanges", Map.of(
                "document", RabbitMQConfig.EXCHANGE_DOCUMENT,
                "task", RabbitMQConfig.EXCHANGE_TASK,
                "notification", RabbitMQConfig.EXCHANGE_NOTIFICATION,
                "deadLetter", RabbitMQConfig.EXCHANGE_DEAD_LETTER
        ));
        
        // Queues
        info.put("queues", Map.of(
                "documentProcess", RabbitMQConfig.QUEUE_DOCUMENT_PROCESS,
                "documentVector", RabbitMQConfig.QUEUE_DOCUMENT_VECTOR,
                "taskExecute", RabbitMQConfig.QUEUE_TASK_EXECUTE,
                "taskResult", RabbitMQConfig.QUEUE_TASK_RESULT,
                "notificationEmail", RabbitMQConfig.QUEUE_NOTIFICATION_EMAIL,
                "notificationWebsocket", RabbitMQConfig.QUEUE_NOTIFICATION_WEBSOCKET,
                "deadLetter", RabbitMQConfig.QUEUE_DEAD_LETTER
        ));
        
        return R.success(info);
    }

    /**
     * Send test notification
     */
    @PostMapping("/test/notification")
    @Operation(summary = "Send test notification", description = "Send a test notification message")
    public R<String> sendTestNotification(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "Test Notification") String title,
            @RequestParam(defaultValue = "This is a test notification") String content) {
        
        NotificationMessage message = NotificationMessage.info(userId, title, content);
        messageProducer.sendNotification(message);
        
        log.info("Test notification sent: userId={}, title={}", userId, title);
        return R.success("Test notification sent successfully");
    }

    /**
     * Send test document process message
     */
    @PostMapping("/test/document-process")
    @Operation(summary = "Send test document process", description = "Send a test document processing message")
    public R<String> sendTestDocumentProcess(
            @RequestParam Long documentId,
            @RequestParam(defaultValue = "Test Document") String title) {
        
        DocumentProcessMessage message = DocumentProcessMessage.create(
                documentId, title, "/test/path.pdf", "PDF", 1L);
        messageProducer.sendDocumentProcessMessage(message);
        
        log.info("Test document process message sent: documentId={}", documentId);
        return R.success("Test document process message sent successfully");
    }

    /**
     * Notify document ready (test)
     */
    @PostMapping("/test/document-ready")
    @Operation(summary = "Send document ready notification", description = "Send a document ready notification")
    public R<String> notifyDocumentReady(
            @RequestParam Long userId,
            @RequestParam Long documentId,
            @RequestParam String documentTitle) {
        
        messageProducer.notifyDocumentReady(userId, documentId, documentTitle);
        
        log.info("Document ready notification sent: userId={}, documentId={}", userId, documentId);
        return R.success("Document ready notification sent successfully");
    }

    /**
     * Notify task complete (test)
     */
    @PostMapping("/test/task-complete")
    @Operation(summary = "Send task complete notification", description = "Send a task completion notification")
    public R<String> notifyTaskComplete(
            @RequestParam Long userId,
            @RequestParam Long taskId,
            @RequestParam String taskName,
            @RequestParam(defaultValue = "true") boolean success) {
        
        messageProducer.notifyTaskComplete(userId, taskId, taskName, success);
        
        log.info("Task complete notification sent: userId={}, taskId={}, success={}", 
                userId, taskId, success);
        return R.success("Task complete notification sent successfully");
    }

    /**
     * Send system alert (test)
     */
    @PostMapping("/test/system-alert")
    @Operation(summary = "Send system alert", description = "Send a system alert notification")
    public R<String> sendSystemAlert(
            @RequestParam Long userId,
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam(defaultValue = "WARNING") String level) {
        
        messageProducer.notifySystemAlert(userId, title, content, level);
        
        log.info("System alert sent: userId={}, level={}", userId, level);
        return R.success("System alert sent successfully");
    }
}
