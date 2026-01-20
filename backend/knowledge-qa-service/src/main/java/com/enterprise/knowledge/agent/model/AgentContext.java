package com.enterprise.knowledge.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 执行上下文
 * 包含 Agent 执行所需的所有环境信息
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentContext {

    /**
     * 会话 ID
     */
    private String sessionId;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 对话历史
     */
    private List<ChatMessage> chatHistory;

    /**
     * 可用工具列表
     */
    private List<String> availableTools;

    /**
     * 知识库 ID 列表
     */
    private List<Long> knowledgeBaseIds;

    /**
     * 系统提示词
     */
    private String systemPrompt;

    /**
     * 最大迭代次数
     */
    @Builder.Default
    private int maxIterations = 10;

    /**
     * 超时时间（毫秒）
     */
    @Builder.Default
    private long timeout = 60000;

    /**
     * 温度参数
     */
    @Builder.Default
    private double temperature = 0.7;

    /**
     * 是否启用记忆
     */
    @Builder.Default
    private boolean enableMemory = true;

    /**
     * 扩展参数
     */
    @Builder.Default
    private Map<String, Object> extras = new HashMap<>();

    /**
     * 聊天消息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatMessage {
        private String role;  // user, assistant, system
        private String content;
        private long timestamp;
    }

    /**
     * 添加扩展参数
     */
    public void putExtra(String key, Object value) {
        if (extras == null) {
            extras = new HashMap<>();
        }
        extras.put(key, value);
    }

    /**
     * 获取扩展参数
     */
    @SuppressWarnings("unchecked")
    public <T> T getExtra(String key, Class<T> clazz) {
        if (extras == null) {
            return null;
        }
        Object value = extras.get(key);
        if (value != null && clazz.isInstance(value)) {
            return (T) value;
        }
        return null;
    }
}
