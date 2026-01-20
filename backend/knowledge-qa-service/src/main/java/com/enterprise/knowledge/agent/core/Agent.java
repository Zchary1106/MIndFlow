package com.enterprise.knowledge.agent.core;

import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;

/**
 * Base Agent Interface
 * 
 * Agent 是一个自主的 AI 实体，能够感知环境、做出决策并执行动作
 * 
 * @author Enterprise AI Team
 */
public interface Agent {

    /**
     * 获取 Agent ID
     */
    String getId();

    /**
     * 获取 Agent 名称
     */
    String getName();

    /**
     * 获取 Agent 类型
     */
    AgentType getType();

    /**
     * 获取 Agent 描述
     */
    String getDescription();

    /**
     * 初始化 Agent
     */
    void initialize(AgentContext context);

    /**
     * 执行任务
     * 
     * @param task 要执行的任务
     * @return 执行结果
     */
    AgentResult execute(AgentTask task);

    /**
     * 判断是否可以处理该任务
     */
    boolean canHandle(AgentTask task);

    /**
     * 获取 Agent 能力列表
     */
    String[] getCapabilities();

    /**
     * 获取 Agent 状态
     */
    AgentStatus getStatus();

    /**
     * 停止 Agent
     */
    void stop();
}
