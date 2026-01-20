package com.enterprise.knowledge.mq.consumer;

import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import com.enterprise.knowledge.mq.message.NotificationMessage;
import com.enterprise.knowledge.websocket.handler.NotificationWebSocketHandler;
import com.enterprise.knowledge.service.EmailService;
import com.enterprise.common.security.mapper.SysUserMapper;
import com.enterprise.common.security.domain.SysUser;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Notification Message Consumer
 * Handles notification delivery via various channels
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationMessageConsumer {

    private final NotificationWebSocketHandler webSocketHandler;
    private final EmailService emailService;
    private final SysUserMapper sysUserMapper;

    /**
     * Handle WebSocket notifications
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NOTIFICATION_WEBSOCKET)
    public void handleWebSocketNotification(NotificationMessage message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        
        log.info("Received WebSocket notification: type={}, userId={}", 
                message.getType(), message.getUserId());
        
        try {
            // Send notification via WebSocket
            sendWebSocketNotification(message);
            
            // Acknowledge message
            channel.basicAck(deliveryTag, false);
            
            log.debug("WebSocket notification sent: notificationId={}", message.getNotificationId());
            
        } catch (Exception e) {
            log.error("Error sending WebSocket notification: {}", e.getMessage(), e);
            try {
                // Don't requeue - notification failures are non-critical
                channel.basicAck(deliveryTag, false);
            } catch (Exception ex) {
                log.error("Error acknowledging message", ex);
            }
        }
    }

    /**
     * Handle Email notifications
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NOTIFICATION_EMAIL)
    public void handleEmailNotification(NotificationMessage message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        
        log.info("Received Email notification: type={}, userId={}", 
                message.getType(), message.getUserId());
        
        try {
            // Send notification via Email
            sendEmailNotification(message);
            
            // Acknowledge message
            channel.basicAck(deliveryTag, false);
            
            log.debug("Email notification sent: notificationId={}", message.getNotificationId());
            
        } catch (Exception e) {
            log.error("Error sending Email notification: {}", e.getMessage(), e);
            try {
                // Requeue for retry (email is more important)
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("Error rejecting message", ex);
            }
        }
    }

    /**
     * Send notification via WebSocket
     */
    private void sendWebSocketNotification(NotificationMessage message) {
        Long userId = message.getUserId();
        
        if (userId == null) {
            log.warn("Cannot send WebSocket notification: userId is null");
            return;
        }
        
        // Check if user is online
        if (!webSocketHandler.isUserOnline(userId)) {
            log.info("User {} is not online, WebSocket notification skipped", userId);
            // Could store for later delivery when user comes online
            return;
        }
        
        // Send via WebSocket
        boolean sent = webSocketHandler.sendToUser(userId, message);
        
        if (sent) {
            log.info("WebSocket notification sent to user {}: title={}", userId, message.getTitle());
        } else {
            log.warn("Failed to send WebSocket notification to user {}", userId);
        }
    }

    /**
     * Send notification via Email
     */
    private void sendEmailNotification(NotificationMessage message) {
        Long userId = message.getUserId();
        
        if (userId == null) {
            log.warn("Cannot send email notification: userId is null");
            return;
        }
        
        try {
            // Look up user email from database
            SysUser user = sysUserMapper.selectById(userId);
            if (user == null || user.getEmail() == null || user.getEmail().isEmpty()) {
                log.warn("Cannot send email notification: user {} has no email", userId);
                return;
            }
            
            String email = user.getEmail();
            String subject = message.getTitle();
            String content = buildEmailContent(message);
            
            // Send via email service
            emailService.sendHtmlMail(email, subject, content);
            
            log.info("Email notification sent to user {}: email={}, title={}", 
                    userId, email, message.getTitle());
                    
        } catch (Exception e) {
            log.error("Failed to send email notification to user {}: {}", userId, e.getMessage(), e);
            throw new RuntimeException("Email send failed", e);
        }
    }
    
    /**
     * Build HTML email content from notification message
     */
    private String buildEmailContent(NotificationMessage message) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body>");
        html.append("<div style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;'>");
        html.append("<h2 style='color: #1890ff;'>").append(escapeHtml(message.getTitle())).append("</h2>");
        html.append("<div style='padding: 20px; background-color: #f5f5f5; border-radius: 8px;'>");
        html.append("<p>").append(escapeHtml(message.getContent())).append("</p>");
        html.append("</div>");
        html.append("<p style='color: #999; font-size: 12px; margin-top: 20px;'>");
        html.append("通知类型: ").append(message.getType());
        html.append(" | 时间: ").append(message.getTimestamp());
        html.append("</p>");
        html.append("</div></body></html>");
        return html.toString();
    }
    
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
