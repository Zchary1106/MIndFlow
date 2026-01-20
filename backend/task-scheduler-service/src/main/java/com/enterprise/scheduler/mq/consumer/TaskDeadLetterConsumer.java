package com.enterprise.scheduler.mq.consumer;

import com.enterprise.scheduler.mq.config.TaskRabbitMQConfig;
import com.enterprise.scheduler.service.AlertService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Dead Letter Consumer
 * Handles failed messages from the dead letter queue
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskDeadLetterConsumer {

    private final JdbcTemplate jdbcTemplate;
    private final AlertService alertService;

    /**
     * Handle dead letter messages
     * These are messages that failed processing after max retries
     */
    @RabbitListener(queues = TaskRabbitMQConfig.DEAD_LETTER_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void handleDeadLetter(Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        
        String originalExchange = message.getMessageProperties().getReceivedExchange();
        String originalRoutingKey = message.getMessageProperties().getReceivedRoutingKey();
        String messageBody = new String(message.getBody());
        
        log.error("Received dead letter message:\n" +
                "  Original Exchange: {}\n" +
                "  Original Routing Key: {}\n" +
                "  Message Body: {}\n" +
                "  Message Properties: {}",
                originalExchange, originalRoutingKey, messageBody, 
                message.getMessageProperties());
        
        try {
            // Store in dead letter table for manual review
            storeDeadLetter(originalExchange, originalRoutingKey, messageBody, message);
            
            // Send alert to admin
            sendDeadLetterAlert(originalExchange, originalRoutingKey, messageBody);
            
            // Log for manual inspection
            log.warn("Dead letter stored for manual review: exchange={}, routingKey={}", 
                    originalExchange, originalRoutingKey);
            
            // ACK to remove from queue (already in DLQ, don't want infinite loop)
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Failed to process dead letter: {}", e.getMessage(), e);
            try {
                // Requeue for retry
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ex) {
                log.error("Failed to NACK dead letter", ex);
            }
        }
    }
    
    /**
     * Store dead letter in database for manual review
     */
    private void storeDeadLetter(String exchange, String routingKey, String messageBody, Message message) {
        try {
            String sql = "INSERT INTO dead_letter_messages (exchange_name, routing_key, message_body, " +
                    "message_properties, created_at, status) VALUES (?, ?, ?, ?, ?, ?)";
            
            String properties = message.getMessageProperties().toString();
            
            jdbcTemplate.update(sql, 
                    exchange, 
                    routingKey, 
                    messageBody, 
                    properties,
                    LocalDateTime.now(),
                    "PENDING");
            
            log.info("Dead letter stored in database: exchange={}, routingKey={}", exchange, routingKey);
        } catch (Exception e) {
            log.error("Failed to store dead letter in database: {}", e.getMessage(), e);
            // Don't throw - we still want to process the message
        }
    }
    
    /**
     * Send alert to admin about dead letter
     */
    private void sendDeadLetterAlert(String exchange, String routingKey, String messageBody) {
        try {
            String title = "Dead Letter Alert";
            String content = String.format(
                    "A message has been moved to the dead letter queue after failing processing.\\n\\n" +
                    "Exchange: %s\\n" +
                    "Routing Key: %s\\n" +
                    "Message Preview: %s\\n\\n" +
                    "Please review and take appropriate action.",
                    exchange,
                    routingKey,
                    messageBody.length() > 200 ? messageBody.substring(0, 200) + "..." : messageBody
            );
            
            alertService.sendSystemAlert(title, content);
            log.info("Dead letter alert sent to admin");
        } catch (Exception e) {
            log.warn("Failed to send dead letter alert: {}", e.getMessage());
            // Non-critical, don't throw
        }
    }
}
