package com.enterprise.knowledge.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 创建/更新工作流 DTO
 */
@Data
public class WorkflowDTO {

    private Long id;

    @NotBlank(message = "工作流名称不能为空")
    private String name;

    private String description;

    private String icon;

    /** 节点 JSON 数据 */
    private String nodes;

    /** 边 JSON 数据 */
    private String edges;

    /** 全局变量 JSON */
    private String variables;

    /** 状态: draft, published, archived */
    private String status;
}
