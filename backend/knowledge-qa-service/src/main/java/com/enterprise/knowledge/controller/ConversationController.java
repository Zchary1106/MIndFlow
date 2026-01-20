package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.utils.SecurityUtils;
import com.enterprise.knowledge.service.ConversationService;
import com.enterprise.knowledge.service.ConversationService.ConversationInfo;
import com.enterprise.knowledge.service.ConversationService.ConversationMessage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 会话管理控制器
 *
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
@Tag(name = "Conversation", description = "会话管理接口")
public class ConversationController {

    private final ConversationService conversationService;

    @PostMapping
    @Operation(summary = "创建会话", description = "创建新的对话会话")
    @RequiresAuthentication
    public Result<String> createConversation(@RequestBody(required = false) CreateConversationRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        String title = request != null ? request.getTitle() : null;
        String conversationId = conversationService.createConversation(userId, title);
        return Result.success(conversationId);
    }

    @GetMapping
    @Operation(summary = "获取会话列表", description = "获取当前用户的所有会话")
    @RequiresAuthentication
    public Result<List<ConversationInfo>> getUserConversations() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<ConversationInfo> conversations = conversationService.getUserConversations(userId);
        return Result.success(conversations);
    }

    @GetMapping("/{conversationId}/messages")
    @Operation(summary = "获取会话历史", description = "获取指定会话的消息历史")
    @RequiresAuthentication
    public Result<List<ConversationMessage>> getHistory(
            @PathVariable String conversationId,
            @RequestParam(defaultValue = "20") int limit) {
        List<ConversationMessage> history = conversationService.getHistory(conversationId, limit);
        return Result.success(history);
    }

    @PostMapping("/{conversationId}/messages")
    @Operation(summary = "添加消息", description = "向会话添加消息")
    @RequiresAuthentication
    public Result<Void> addMessage(
            @PathVariable String conversationId,
            @Valid @RequestBody AddMessageRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        conversationService.addMessage(conversationId, userId, request.getRole(), request.getContent());
        return Result.success();
    }

    @DeleteMapping("/{conversationId}")
    @Operation(summary = "删除会话", description = "删除指定会话")
    @RequiresAuthentication
    public Result<Void> deleteConversation(@PathVariable String conversationId) {
        Long userId = SecurityUtils.getCurrentUserId();
        conversationService.deleteConversation(conversationId, userId);
        return Result.success();
    }

    @DeleteMapping("/{conversationId}/messages")
    @Operation(summary = "清空会话历史", description = "清空指定会话的所有消息")
    @RequiresAuthentication
    public Result<Void> clearHistory(@PathVariable String conversationId) {
        conversationService.clearHistory(conversationId);
        return Result.success();
    }

    @Data
    public static class CreateConversationRequest {
        private String title;
    }

    @Data
    public static class AddMessageRequest {
        @NotBlank(message = "角色不能为空")
        private String role;
        
        @NotBlank(message = "内容不能为空")
        private String content;
    }
}
