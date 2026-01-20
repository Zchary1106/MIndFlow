package com.enterprise.knowledge.domain.dto;

import lombok.Data;

/**
 * 执行工作流 DTO
 */
@Data
public class WorkflowExecuteDTO {

    /** 工作流 ID */
    private Long workflowId;

    /** 输入数据 JSON */
    private String inputData;

    /** 触发类型: manual, webhook, schedule */
    private String triggerType;
}
