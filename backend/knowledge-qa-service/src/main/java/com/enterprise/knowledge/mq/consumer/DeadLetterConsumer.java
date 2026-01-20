package com.enterprise.knowledge.mq.consumer;

import com.enterprise.knowledge.domain.entity.DeadLetterRecord;
import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import com.enterprise.knowledge.service.DeadLetterService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Headers;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Dead Letter Consumer
 * Handles messages that failed processing after max retries
 * Stores in database and sends email alerts
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeadLetterConsumer {

    private final DeadLetterService deadLetterService;

    /**
     * Handle dead letter messages
     * Store in database and send email alert
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_DEAD_LETTER)
    public void handleDeadLetter(Object message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag,
            @Headers Map<String, Object> headers) {
        
        log.error("Received dead letter message: {}", message);
        log.error("Headers: {}", headers);
        
        try {
            // Store dead letter and send email alert
            DeadLetterRecord record = deadLetterService.storeDeadLetter(message, headers);
            
            log.info("Dead letter processed and stored: id={}, queue={}", 
                    record.getId(), record.getOriginalQueue());
            
            // Acknowledge to prevent infinite loop
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Error processing dead letter: {}", e.getMessage(), e);
            try {
                // Still ACK to prevent infinite loop in DLQ
                channel.basicAck(deliveryTag, false);
            } catch (Exception ex) {
                log.error("Error acknowledging dead letter", ex);
            }
        }
    }
}
