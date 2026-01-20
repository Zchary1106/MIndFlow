package com.enterprise.knowledge.agent.core;

import lombok.Getter;

/**
 * Agent 状态枚举
 * 
 * @author Enterprise AI Team
 */
@Getter
public enum AgentStatus {

    /**
     * 空闲 - 等待任务
     */
    IDLE("idle", "空闲"),

    /**
     * 运行中 - 正在执行任务
     */
    RUNNING("running", "运行中"),

    /**
     * 思考中 - 正在推理决策
     */
    THINKING("thinking", "思考中"),

    /**
     * 等待 - 等待外部响应
     */
    WAITING("waiting", "等待中"),

    /**
     * 暂停 - 任务暂停
     */
    PAUSED("paused", "已暂停"),

    /**
     * 完成 - 任务完成
     */
    COMPLETED("completed", "已完成"),

    /**
     * 错误 - 发生错误
     */
    ERROR("error", "错误"),

    /**
     * 停止 - 已停止
     */
    STOPPED("stopped", "已停止"),

    /**
     * 就绪 - 准备好接受任务
     */
    READY("ready", "就绪");

    private final String code;
    private final String name;

    AgentStatus(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
