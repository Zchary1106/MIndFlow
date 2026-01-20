package com.enterprise.knowledge.agent.tool;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Agent 工具接口
 * 工具是 Agent 与外部世界交互的方式
 * 
 * @author Enterprise AI Team
 */
public interface Tool {

    /**
     * 获取工具名称
     */
    String getName();

    /**
     * 获取工具描述
     */
    String getDescription();

    /**
     * 获取参数定义
     */
    List<ToolParameter> getParameters();

    /**
     * 执行工具
     * 
     * @param params 参数
     * @return 执行结果
     */
    ToolResult execute(Map<String, Object> params);

    /**
     * 获取使用示例
     */
    String getExample();

    /**
     * 工具参数定义
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class ToolParameter {
        private String name;
        private String type;          // string, number, boolean, array, object
        private String description;
        private boolean required;
        private Object defaultValue;
        private List<String> enumValues;
    }

    /**
     * 工具执行结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class ToolResult {
        private boolean success;
        private String output;
        private Object data;
        private String error;
        private long duration;
        private String message;

        public static ToolResult success(String output) {
            return ToolResult.builder().success(true).output(output).message(output).build();
        }

        public static ToolResult success(String output, Object data) {
            return ToolResult.builder().success(true).output(output).data(data).message(output).build();
        }

        public static ToolResult failure(String error) {
            return ToolResult.builder().success(false).error(error).message(error).build();
        }

        /**
         * Get message (returns output if success, error if failure)
         */
        public String getMessage() {
            return message != null ? message : (success ? output : error);
        }
    }
}
