package com.enterprise.knowledge.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.enterprise.knowledge.mq.message.NotificationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Notification WebSocket Handler
 * Manages WebSocket sessions and sends notifications to connected users
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    // Store active sessions: userId -> WebSocketSession
    private static final Map<Long, WebSocketSession> USER_SESSIONS = new ConcurrentHashMap<>();
    
    // Store session to userId mapping for cleanup
    private static final Map<String, Long> SESSION_USER_MAP = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = getUserId(session);
        if (userId != null) {
            // Close existing session if user reconnects
            WebSocketSession existingSession = USER_SESSIONS.get(userId);
            if (existingSession != null && existingSession.isOpen()) {
                log.info("Closing existing session for user: {}", userId);
                existingSession.close(CloseStatus.NORMAL.withReason("New connection established"));
            }
            
            USER_SESSIONS.put(userId, session);
            SESSION_USER_MAP.put(session.getId(), userId);
            
            log.info("WebSocket connection established: userId={}, sessionId={}, total connections={}", 
                    userId, session.getId(), USER_SESSIONS.size());
            
            // Send welcome message
            sendWelcomeMessage(session, userId);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long userId = getUserId(session);
        String payload = message.getPayload();
        
        log.debug("Received message from user {}: {}", userId, payload);
        
        // Handle ping/pong for connection keep-alive
        if ("ping".equalsIgnoreCase(payload)) {
            session.sendMessage(new TextMessage("{\"type\":\"pong\",\"timestamp\":" + System.currentTimeMillis() + "}"));
            return;
        }
        
        // Handle other client messages if needed
        // For now, just acknowledge
        session.sendMessage(new TextMessage("{\"type\":\"ack\",\"received\":true}"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        Long userId = SESSION_USER_MAP.remove(session.getId());
        if (userId != null) {
            USER_SESSIONS.remove(userId);
            log.info("WebSocket connection closed: userId={}, status={}, remaining connections={}", 
                    userId, status, USER_SESSIONS.size());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        Long userId = getUserId(session);
        log.error("WebSocket transport error for user {}: {}", userId, exception.getMessage());
        
        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    // ==================== Public Methods for Sending Notifications ====================

    /**
     * Send notification to a specific user
     */
    public boolean sendToUser(Long userId, NotificationMessage notification) {
        WebSocketSession session = USER_SESSIONS.get(userId);
        if (session != null && session.isOpen()) {
            try {
                String json = JSON.toJSONString(Map.of(
                        "type", "notification",
                        "data", notification,
                        "timestamp", System.currentTimeMillis()
                ));
                session.sendMessage(new TextMessage(json));
                log.debug("Notification sent to user {}: {}", userId, notification.getTitle());
                return true;
            } catch (IOException e) {
                log.error("Failed to send notification to user {}: {}", userId, e.getMessage());
                return false;
            }
        } else {
            log.debug("User {} not connected, notification not sent", userId);
            return false;
        }
    }

    /**
     * Send notification to multiple users
     */
    public int sendToUsers(Iterable<Long> userIds, NotificationMessage notification) {
        int sentCount = 0;
        for (Long userId : userIds) {
            if (sendToUser(userId, notification)) {
                sentCount++;
            }
        }
        return sentCount;
    }

    /**
     * Broadcast notification to all connected users
     */
    public int broadcast(NotificationMessage notification) {
        String json = JSON.toJSONString(Map.of(
                "type", "broadcast",
                "data", notification,
                "timestamp", System.currentTimeMillis()
        ));
        TextMessage message = new TextMessage(json);
        
        int sentCount = 0;
        for (Map.Entry<Long, WebSocketSession> entry : USER_SESSIONS.entrySet()) {
            WebSocketSession session = entry.getValue();
            if (session.isOpen()) {
                try {
                    session.sendMessage(message);
                    sentCount++;
                } catch (IOException e) {
                    log.error("Failed to broadcast to user {}: {}", entry.getKey(), e.getMessage());
                }
            }
        }
        log.info("Broadcast sent to {} users", sentCount);
        return sentCount;
    }

    /**
     * Check if user is online
     */
    public boolean isUserOnline(Long userId) {
        WebSocketSession session = USER_SESSIONS.get(userId);
        return session != null && session.isOpen();
    }

    /**
     * Get count of online users
     */
    public int getOnlineUserCount() {
        return (int) USER_SESSIONS.values().stream().filter(WebSocketSession::isOpen).count();
    }

    /**
     * Get all online user IDs
     */
    public java.util.Set<Long> getOnlineUserIds() {
        return USER_SESSIONS.keySet();
    }

    // ==================== Private Helper Methods ====================

    private Long getUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        return userId != null ? (Long) userId : null;
    }

    private void sendWelcomeMessage(WebSocketSession session, Long userId) {
        try {
            String json = JSON.toJSONString(Map.of(
                    "type", "connected",
                    "message", "Welcome! You are now connected to the notification service.",
                    "userId", userId,
                    "timestamp", System.currentTimeMillis()
            ));
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.error("Failed to send welcome message to user {}", userId, e);
        }
    }
}
