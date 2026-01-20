package com.enterprise.knowledge.websocket.service;

import com.enterprise.knowledge.mq.message.NotificationMessage;
import com.enterprise.knowledge.websocket.handler.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

/**
 * WebSocket Notification Service
 * Provides high-level API for sending WebSocket notifications
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketNotificationService {

    private final NotificationWebSocketHandler webSocketHandler;

    /**
     * Send notification to a specific user
     */
    public boolean sendToUser(Long userId, NotificationMessage notification) {
        return webSocketHandler.sendToUser(userId, notification);
    }

    /**
     * Send notification to a specific user with simple parameters
     */
    public boolean sendToUser(Long userId, String title, String content, String type) {
        NotificationMessage notification = NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .userId(userId)
                .title(title)
                .content(content)
                .type(type)
                .level("INFO")
                .channel("WEBSOCKET")
                .createdAt(java.time.LocalDateTime.now())
                .build();
        return sendToUser(userId, notification);
    }

    /**
     * Send success notification
     */
    public boolean sendSuccess(Long userId, String title, String content) {
        NotificationMessage notification = NotificationMessage.success(userId, title, content);
        return sendToUser(userId, notification);
    }

    /**
     * Send error notification
     */
    public boolean sendError(Long userId, String title, String content) {
        NotificationMessage notification = NotificationMessage.error(userId, title, content);
        return sendToUser(userId, notification);
    }

    /**
     * Send info notification
     */
    public boolean sendInfo(Long userId, String title, String content) {
        NotificationMessage notification = NotificationMessage.info(userId, title, content);
        return sendToUser(userId, notification);
    }

    /**
     * Send document ready notification
     */
    public boolean notifyDocumentReady(Long userId, Long documentId, String documentTitle) {
        NotificationMessage notification = NotificationMessage.success(
                userId,
                "文档处理完成",
                "文档 '" + documentTitle + "' 已完成向量化，可以开始问答了"
        );
        notification.setType("DOCUMENT_READY");
        notification.setData(Map.of("documentId", documentId, "action", "view"));
        return sendToUser(userId, notification);
    }

    /**
     * Send task completion notification
     */
    public boolean notifyTaskComplete(Long userId, Long taskId, String taskName, boolean success) {
        NotificationMessage notification = success
                ? NotificationMessage.success(userId, "任务完成", "任务 '" + taskName + "' 执行成功")
                : NotificationMessage.error(userId, "任务失败", "任务 '" + taskName + "' 执行失败，请查看详情");
        notification.setType("TASK_COMPLETE");
        notification.setData(Map.of("taskId", taskId, "success", success));
        return sendToUser(userId, notification);
    }

    /**
     * Send system alert
     */
    public boolean sendSystemAlert(Long userId, String title, String content, String level) {
        NotificationMessage notification = NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .userId(userId)
                .title(title)
                .content(content)
                .type("SYSTEM_ALERT")
                .level(level)
                .channel("WEBSOCKET")
                .createdAt(java.time.LocalDateTime.now())
                .build();
        return sendToUser(userId, notification);
    }

    /**
     * Broadcast to all online users
     */
    public int broadcast(String title, String content, String type) {
        NotificationMessage notification = NotificationMessage.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .title(title)
                .content(content)
                .type(type)
                .level("INFO")
                .channel("WEBSOCKET")
                .createdAt(java.time.LocalDateTime.now())
                .build();
        return webSocketHandler.broadcast(notification);
    }

    /**
     * Check if user is online
     */
    public boolean isUserOnline(Long userId) {
        return webSocketHandler.isUserOnline(userId);
    }

    /**
     * Get online user count
     */
    public int getOnlineUserCount() {
        return webSocketHandler.getOnlineUserCount();
    }

    /**
     * Get all online user IDs
     */
    public Set<Long> getOnlineUserIds() {
        return webSocketHandler.getOnlineUserIds();
    }
}
