package com.enterprise.knowledge.agent.core;

import lombok.Getter;

/**
 * Agent 类型枚举
 * 
 * @author Enterprise AI Team
 */
@Getter
public enum AgentType {

    /**
     * 问答代理 - 处理知识库问答
     */
    QA_AGENT("qa", "问答代理", "基于知识库回答用户问题"),

    /**
     * 搜索代理 - 智能搜索
     */
    SEARCH_AGENT("search", "搜索代理", "智能搜索文档和知识"),

    /**
     * 摘要代理 - 文档摘要生成
     */
    SUMMARY_AGENT("summary", "摘要代理", "生成文档摘要和要点提取"),

    /**
     * 分析代理 - 数据分析
     */
    ANALYSIS_AGENT("analysis", "分析代理", "数据分析和报告生成"),

    /**
     * 对话代理 - 多轮对话
     */
    CONVERSATION_AGENT("conversation", "对话代理", "支持上下文的多轮对话"),

    /**
     * 工作流代理 - 复杂任务编排
     */
    WORKFLOW_AGENT("workflow", "工作流代理", "编排和执行复杂工作流"),

    /**
     * 代码代理 - 代码生成与解释
     */
    CODE_AGENT("code", "代码代理", "代码生成、解释和审查"),

    /**
     * 规划代理 - 任务规划
     */
    PLANNER_AGENT("planner", "规划代理", "任务分解和执行计划制定"),

    /**
     * 智能助手代理 - 通用助手
     */
    ASSISTANT("assistant", "智能助手", "通用智能助手"),

    /**
     * 工作流代理 - 别名
     */
    WORKFLOW("workflow", "工作流代理", "编排和执行复杂工作流");

    private final String code;
    private final String name;
    private final String description;

    AgentType(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }

    public static AgentType fromCode(String code) {
        for (AgentType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown agent type: " + code);
    }
}
