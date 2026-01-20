package com.enterprise.knowledge.agent.model;

import com.enterprise.knowledge.agent.core.AgentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 执行结果
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentResult {

    /**
     * 任务 ID
     */
    private String taskId;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 最终输出
     */
    private String output;

    /**
     * 结构化数据
     */
    private Object data;

    /**
     * 错误信息
     */
    private String error;

    /**
     * Agent 状态
     */
    private AgentStatus status;

    /**
     * 思考过程/推理链
     */
    @Builder.Default
    private List<ThoughtStep> thoughtProcess = new ArrayList<>();

    /**
     * 使用的工具记录
     */
    @Builder.Default
    private List<ToolUsage> toolUsages = new ArrayList<>();

    /**
     * Token 使用统计
     */
    private TokenUsage tokenUsage;

    /**
     * 执行耗时（毫秒）
     */
    private long executionTime;

    /**
     * 迭代次数
     */
    private int iterations;

    /**
     * 元数据
     */
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();

    /**
     * 思考步骤
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThoughtStep {
        private int step;
        private String thought;      // 思考内容
        private String action;       // 采取的行动
        private String actionInput;  // 行动输入
        private String observation;  // 观察结果
        private long timestamp;
    }

    /**
     * 工具使用记录
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolUsage {
        private String toolName;
        private String input;
        private String output;
        private boolean success;
        private long duration;
    }

    /**
     * Token 使用统计
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenUsage {
        private int promptTokens;
        private int completionTokens;
        private int totalTokens;
    }

    /**
     * 创建成功结果
     */
    public static AgentResult success(String taskId, String output) {
        return AgentResult.builder()
                .taskId(taskId)
                .success(true)
                .output(output)
                .status(AgentStatus.COMPLETED)
                .build();
    }

    /**
     * 创建失败结果
     */
    public static AgentResult failure(String taskId, String error) {
        return AgentResult.builder()
                .taskId(taskId)
                .success(false)
                .error(error)
                .status(AgentStatus.ERROR)
                .build();
    }

    /**
     * 添加思考步骤
     */
    public void addThoughtStep(ThoughtStep step) {
        if (thoughtProcess == null) {
            thoughtProcess = new ArrayList<>();
        }
        thoughtProcess.add(step);
    }

    /**
     * 添加工具使用记录
     */
    public void addToolUsage(ToolUsage usage) {
        if (toolUsages == null) {
            toolUsages = new ArrayList<>();
        }
        toolUsages.add(usage);
    }
}
