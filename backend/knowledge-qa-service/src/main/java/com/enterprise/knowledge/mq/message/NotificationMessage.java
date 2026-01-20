package com.enterprise.knowledge.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Notification Message
 * Used for sending notifications via email, WebSocket, etc.
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Notification ID */
    private String notificationId;

    /** Notification type: DOCUMENT_READY, TASK_COMPLETE, SYSTEM_ALERT */
    private String type;

    /** Target user ID */
    private Long userId;

    /** Notification title */
    private String title;

    /** Notification content */
    private String content;

    /** Notification level: INFO, WARNING, ERROR, SUCCESS */
    private String level;

    /** Channel: EMAIL, WEBSOCKET, SMS, PUSH */
    private String channel;

    /** Extra data */
    private Map<String, Object> data;

    /** Message creation time */
    private LocalDateTime createdAt;

    public static NotificationMessage info(Long userId, String title, String content) {
        return NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .type("INFO")
                .userId(userId)
                .title(title)
                .content(content)
                .level("INFO")
                .channel("WEBSOCKET")
                .createdAt(LocalDateTime.now())
                .build();
    }

    public static NotificationMessage success(Long userId, String title, String content) {
        return NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .type("SUCCESS")
                .userId(userId)
                .title(title)
                .content(content)
                .level("SUCCESS")
                .channel("WEBSOCKET")
                .createdAt(LocalDateTime.now())
                .build();
    }

    public static NotificationMessage error(Long userId, String title, String content) {
        return NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .type("ERROR")
                .userId(userId)
                .title(title)
                .content(content)
                .level("ERROR")
                .channel("WEBSOCKET")
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * Get timestamp - returns createdAt as timestamp
     */
    public LocalDateTime getTimestamp() {
        return createdAt;
    }
}
