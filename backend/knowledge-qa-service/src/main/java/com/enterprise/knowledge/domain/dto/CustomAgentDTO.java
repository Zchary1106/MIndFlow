package com.enterprise.knowledge.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 自定义 Agent 创建/更新 DTO
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomAgentDTO {

    /**
     * Agent 名称
     */
    @NotBlank(message = "Agent 名称不能为空")
    @Size(max = 100, message = "名称长度不能超过100个字符")
    private String name;

    /**
     * Agent 描述
     */
    @Size(max = 500, message = "描述长度不能超过500个字符")
    private String description;

    /**
     * Agent 类型
     */
    private String type;

    /**
     * 系统提示词
     */
    @NotBlank(message = "系统提示词不能为空")
    @Size(max = 4000, message = "系统提示词长度不能超过4000个字符")
    private String systemPrompt;

    /**
     * 温度参数 (0-2)
     */
    private Double temperature;

    /**
     * 最大 Token 数
     */
    private Integer maxTokens;

    /**
     * 可用工具列表
     */
    private List<String> tools;

    /**
     * 关联知识库ID列表
     */
    private List<Long> knowledgeBaseIds;

    /**
     * 欢迎语
     */
    @Size(max = 500, message = "欢迎语长度不能超过500个字符")
    private String welcomeMessage;

    /**
     * 图标
     */
    private String icon;

    /**
     * 颜色
     */
    private String color;

    /**
     * 是否公开
     */
    private Boolean isPublic;

    /**
     * 状态
     */
    private String status;
}
