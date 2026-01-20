package com.enterprise.knowledge.websocket.controller;

import com.enterprise.common.core.domain.R;
import com.enterprise.knowledge.websocket.handler.NotificationWebSocketHandler;
import com.enterprise.knowledge.websocket.service.WebSocketNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * WebSocket Status Controller
 * Provides endpoints for monitoring WebSocket connections and testing notifications
 * 
 * @author Enterprise AI Team
 */
@Tag(name = "WebSocket管理", description = "WebSocket连接状态和测试接口")
@RestController
@RequestMapping("/api/websocket")
@RequiredArgsConstructor
public class WebSocketController {

    private final NotificationWebSocketHandler webSocketHandler;
    private final WebSocketNotificationService notificationService;

    @Operation(summary = "获取WebSocket状态", description = "获取当前WebSocket连接状态信息")
    @GetMapping("/status")
    public R<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("onlineUserCount", webSocketHandler.getOnlineUserCount());
        status.put("onlineUserIds", webSocketHandler.getOnlineUserIds());
        status.put("serverTime", System.currentTimeMillis());
        return R.success(status);
    }

    @Operation(summary = "检查用户是否在线", description = "检查指定用户的WebSocket连接状态")
    @GetMapping("/online/{userId}")
    public R<Map<String, Object>> isUserOnline(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("online", webSocketHandler.isUserOnline(userId));
        return R.success(result);
    }

    @Operation(summary = "获取在线用户列表", description = "获取所有在线用户ID")
    @GetMapping("/online-users")
    public R<Set<Long>> getOnlineUsers() {
        return R.success(webSocketHandler.getOnlineUserIds());
    }

    @Operation(summary = "发送测试通知", description = "向指定用户发送测试WebSocket通知")
    @PostMapping("/test/send/{userId}")
    public R<Map<String, Object>> sendTestNotification(
            @Parameter(description = "用户ID") @PathVariable Long userId,
            @Parameter(description = "消息标题") @RequestParam(defaultValue = "测试通知") String title,
            @Parameter(description = "消息内容") @RequestParam(defaultValue = "这是一条测试消息") String content) {
        
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("userOnline", webSocketHandler.isUserOnline(userId));
        
        boolean sent = notificationService.sendInfo(userId, title, content);
        result.put("sent", sent);
        result.put("message", sent ? "通知发送成功" : "通知发送失败（用户可能不在线）");
        
        return R.success(result);
    }

    @Operation(summary = "广播测试通知", description = "向所有在线用户广播测试通知")
    @PostMapping("/test/broadcast")
    public R<Map<String, Object>> broadcastTestNotification(
            @Parameter(description = "消息标题") @RequestParam(defaultValue = "系统广播") String title,
            @Parameter(description = "消息内容") @RequestParam(defaultValue = "这是一条广播测试消息") String content) {
        
        int sentCount = notificationService.broadcast(title, content, "SYSTEM_BROADCAST");
        
        Map<String, Object> result = new HashMap<>();
        result.put("onlineUserCount", webSocketHandler.getOnlineUserCount());
        result.put("sentCount", sentCount);
        result.put("message", sentCount > 0 ? "广播发送成功" : "没有在线用户");
        
        return R.success(result);
    }
}
