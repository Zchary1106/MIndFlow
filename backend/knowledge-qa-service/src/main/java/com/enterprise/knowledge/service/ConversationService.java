package com.enterprise.knowledge.service;

import java.util.List;

/**
 * 会话上下文服务接口
 *
 * @author Enterprise AI Team
 */
public interface ConversationService {

    /**
     * 获取会话历史
     *
     * @param conversationId 会话ID
     * @param limit 限制条数
     * @return 会话消息列表
     */
    List<ConversationMessage> getHistory(String conversationId, int limit);

    /**
     * 添加消息到会话
     *
     * @param conversationId 会话ID
     * @param userId 用户ID
     * @param role 角色 (user/assistant/system)
     * @param content 消息内容
     */
    void addMessage(String conversationId, Long userId, String role, String content);

    /**
     * 创建新会话
     *
     * @param userId 用户ID
     * @param title 会话标题
     * @return 会话ID
     */
    String createConversation(Long userId, String title);

    /**
     * 获取用户的所有会话
     *
     * @param userId 用户ID
     * @return 会话列表
     */
    List<ConversationInfo> getUserConversations(Long userId);

    /**
     * 删除会话
     *
     * @param conversationId 会话ID
     * @param userId 用户ID
     */
    void deleteConversation(String conversationId, Long userId);

    /**
     * 清空会话历史
     *
     * @param conversationId 会话ID
     */
    void clearHistory(String conversationId);

    /**
     * 构建带上下文的提示词
     *
     * @param conversationId 会话ID
     * @param currentQuestion 当前问题
     * @param maxTokens 最大 Token 数
     * @return 带上下文的提示词
     */
    String buildContextualPrompt(String conversationId, String currentQuestion, int maxTokens);

    /**
     * 会话消息
     */
    record ConversationMessage(
            String id,
            String role,
            String content,
            long timestamp
    ) {}

    /**
     * 会话信息
     */
    record ConversationInfo(
            String id,
            String title,
            long createdAt,
            long updatedAt,
            int messageCount
    ) {}
}
