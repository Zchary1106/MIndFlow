package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.ConversationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 会话上下文服务实现
 * 使用 Redis 存储会话历史
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CONVERSATION_KEY = "conversation:";
    private static final String USER_CONVERSATIONS_KEY = "user:conversations:";
    private static final String CONVERSATION_META_KEY = "conversation:meta:";

    @Value("${conversation.max-history:20}")
    private int maxHistory;

    @Value("${conversation.ttl-hours:72}")
    private int ttlHours;

    @Override
    public List<ConversationMessage> getHistory(String conversationId, int limit) {
        String key = CONVERSATION_KEY + conversationId;
        List<String> messages = redisTemplate.opsForList().range(key, 0, limit - 1);
        
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }

        return messages.stream()
                .map(this::deserializeMessage)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public void addMessage(String conversationId, Long userId, String role, String content) {
        String key = CONVERSATION_KEY + conversationId;
        
        ConversationMessage message = new ConversationMessage(
                UUID.randomUUID().toString(),
                role,
                content,
                System.currentTimeMillis()
        );

        try {
            String json = objectMapper.writeValueAsString(message);
            redisTemplate.opsForList().rightPush(key, json);
            
            // 保持最大历史记录数
            Long size = redisTemplate.opsForList().size(key);
            if (size != null && size > maxHistory) {
                redisTemplate.opsForList().leftPop(key);
            }

            // 更新过期时间
            redisTemplate.expire(key, ttlHours, TimeUnit.HOURS);
            
            // 更新会话元信息
            updateConversationMeta(conversationId, content);
            
            log.debug("Added message to conversation: {}", conversationId);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize message", e);
        }
    }

    @Override
    public String createConversation(Long userId, String title) {
        String conversationId = UUID.randomUUID().toString();
        String metaKey = CONVERSATION_META_KEY + conversationId;
        String userConvsKey = USER_CONVERSATIONS_KEY + userId;

        Map<String, String> meta = new HashMap<>();
        meta.put("id", conversationId);
        meta.put("userId", String.valueOf(userId));
        meta.put("title", title != null ? title : "新会话");
        meta.put("createdAt", String.valueOf(System.currentTimeMillis()));
        meta.put("updatedAt", String.valueOf(System.currentTimeMillis()));
        meta.put("messageCount", "0");

        redisTemplate.opsForHash().putAll(metaKey, meta);
        redisTemplate.expire(metaKey, ttlHours, TimeUnit.HOURS);

        // 添加到用户会话列表
        redisTemplate.opsForSet().add(userConvsKey, conversationId);
        redisTemplate.expire(userConvsKey, ttlHours * 2, TimeUnit.HOURS);

        log.info("Created new conversation: {} for user: {}", conversationId, userId);
        return conversationId;
    }

    @Override
    public List<ConversationInfo> getUserConversations(Long userId) {
        String userConvsKey = USER_CONVERSATIONS_KEY + userId;
        Set<String> conversationIds = redisTemplate.opsForSet().members(userConvsKey);

        if (conversationIds == null || conversationIds.isEmpty()) {
            return List.of();
        }

        return conversationIds.stream()
                .map(this::getConversationInfo)
                .filter(Objects::nonNull)
                .sorted((a, b) -> Long.compare(b.updatedAt(), a.updatedAt()))
                .collect(Collectors.toList());
    }

    @Override
    public void deleteConversation(String conversationId, Long userId) {
        String key = CONVERSATION_KEY + conversationId;
        String metaKey = CONVERSATION_META_KEY + conversationId;
        String userConvsKey = USER_CONVERSATIONS_KEY + userId;

        redisTemplate.delete(key);
        redisTemplate.delete(metaKey);
        redisTemplate.opsForSet().remove(userConvsKey, conversationId);

        log.info("Deleted conversation: {}", conversationId);
    }

    @Override
    public void clearHistory(String conversationId) {
        String key = CONVERSATION_KEY + conversationId;
        redisTemplate.delete(key);
        
        // 重置消息计数
        String metaKey = CONVERSATION_META_KEY + conversationId;
        redisTemplate.opsForHash().put(metaKey, "messageCount", "0");
        
        log.info("Cleared history for conversation: {}", conversationId);
    }

    @Override
    public String buildContextualPrompt(String conversationId, String currentQuestion, int maxTokens) {
        List<ConversationMessage> history = getHistory(conversationId, 10);
        
        if (history.isEmpty()) {
            return currentQuestion;
        }

        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("以下是对话历史:\n\n");

        int estimatedTokens = 0;
        List<ConversationMessage> includedMessages = new ArrayList<>();

        // 从最近的消息开始，倒序添加直到达到 token 限制
        for (int i = history.size() - 1; i >= 0; i--) {
            ConversationMessage msg = history.get(i);
            int msgTokens = estimateTokens(msg.content());
            
            if (estimatedTokens + msgTokens > maxTokens * 0.6) {
                break;
            }
            
            includedMessages.add(0, msg);
            estimatedTokens += msgTokens;
        }

        // 构建上下文
        for (ConversationMessage msg : includedMessages) {
            String roleLabel = switch (msg.role()) {
                case "user" -> "用户";
                case "assistant" -> "助手";
                case "system" -> "系统";
                default -> msg.role();
            };
            contextBuilder.append(roleLabel).append(": ").append(msg.content()).append("\n\n");
        }

        contextBuilder.append("---\n\n");
        contextBuilder.append("基于以上对话历史，请回答用户的新问题:\n");
        contextBuilder.append("用户: ").append(currentQuestion);

        return contextBuilder.toString();
    }

    /**
     * 更新会话元信息
     */
    private void updateConversationMeta(String conversationId, String lastMessage) {
        String metaKey = CONVERSATION_META_KEY + conversationId;
        
        if (Boolean.FALSE.equals(redisTemplate.hasKey(metaKey))) {
            return;
        }

        redisTemplate.opsForHash().put(metaKey, "updatedAt", String.valueOf(System.currentTimeMillis()));
        redisTemplate.opsForHash().increment(metaKey, "messageCount", 1);
        
        // 如果标题是默认的，用第一条消息更新
        String title = (String) redisTemplate.opsForHash().get(metaKey, "title");
        if ("新会话".equals(title) && lastMessage != null) {
            String newTitle = lastMessage.length() > 50 
                    ? lastMessage.substring(0, 50) + "..." 
                    : lastMessage;
            redisTemplate.opsForHash().put(metaKey, "title", newTitle);
        }
        
        redisTemplate.expire(metaKey, ttlHours, TimeUnit.HOURS);
    }

    /**
     * 获取会话信息
     */
    private ConversationInfo getConversationInfo(String conversationId) {
        String metaKey = CONVERSATION_META_KEY + conversationId;
        Map<Object, Object> meta = redisTemplate.opsForHash().entries(metaKey);
        
        if (meta.isEmpty()) {
            return null;
        }

        return new ConversationInfo(
                conversationId,
                (String) meta.getOrDefault("title", "未命名会话"),
                Long.parseLong((String) meta.getOrDefault("createdAt", "0")),
                Long.parseLong((String) meta.getOrDefault("updatedAt", "0")),
                Integer.parseInt((String) meta.getOrDefault("messageCount", "0"))
        );
    }

    /**
     * 反序列化消息
     */
    private ConversationMessage deserializeMessage(String json) {
        try {
            return objectMapper.readValue(json, ConversationMessage.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize message", e);
            return null;
        }
    }

    /**
     * 估算 Token 数量（简单实现：每4个字符约1个token）
     */
    private int estimateTokens(String text) {
        if (text == null) return 0;
        return text.length() / 4;
    }
}
