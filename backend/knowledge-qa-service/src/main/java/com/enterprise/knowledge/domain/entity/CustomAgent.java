package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 自定义 Agent 实体
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("custom_agent")
public class CustomAgent {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * Agent 名称
     */
    private String name;

    /**
     * Agent 描述
     */
    private String description;

    /**
     * Agent 类型
     */
    private String type;

    /**
     * 系统提示词
     */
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
     * 可用工具列表 (JSON 数组)
     */
    private String tools;

    /**
     * 关联知识库ID列表 (JSON 数组)
     */
    private String knowledgeBaseIds;

    /**
     * 欢迎语
     */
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
     * 状态: active/inactive
     */
    private String status;

    /**
     * 创建者ID
     */
    private Long creatorId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 是否删除
     */
    @TableLogic
    private Boolean deleted;
}
