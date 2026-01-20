package com.enterprise.knowledge.agent.model;

import com.enterprise.knowledge.agent.core.AgentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Agent 任务
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentTask {

    /**
     * 任务 ID
     */
    private String taskId;

    /**
     * 任务类型
     */
    private AgentType targetAgentType;

    /**
     * 用户输入/指令
     */
    private String input;

    /**
     * 任务目标描述
     */
    private String goal;

    /**
     * 优先级 (1-10)
     */
    @Builder.Default
    private int priority = 5;

    /**
     * 是否需要人工确认
     */
    @Builder.Default
    private boolean requireConfirmation = false;

    /**
     * 是否允许使用工具
     */
    @Builder.Default
    private boolean allowToolUse = true;

    /**
     * 是否流式输出
     */
    @Builder.Default
    private boolean streaming = false;

    /**
     * 任务参数
     */
    @Builder.Default
    private Map<String, Object> params = new HashMap<>();

    /**
     * 上下文信息
     */
    private AgentContext context;

    /**
     * 创建时间
     */
    @Builder.Default
    private long createdAt = System.currentTimeMillis();

    /**
     * 添加参数
     */
    public void addParam(String key, Object value) {
        if (params == null) {
            params = new HashMap<>();
        }
        params.put(key, value);
    }

    /**
     * 获取参数
     */
    @SuppressWarnings("unchecked")
    public <T> T getParam(String key, Class<T> clazz) {
        if (params == null) {
            return null;
        }
        Object value = params.get(key);
        if (value != null && clazz.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 获取字符串参数
     */
    public String getParamAsString(String key) {
        Object value = params.get(key);
        return value != null ? value.toString() : null;
    }
}
