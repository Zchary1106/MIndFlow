package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.enterprise.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 工作流执行记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("workflow_execution")
public class WorkflowExecution extends BaseEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 工作流 ID */
    private Long workflowId;

    /** 执行状态: pending, running, completed, failed, cancelled */
    private String status;

    /** 输入数据 JSON */
    private String inputData;

    /** 输出数据 JSON */
    private String outputData;

    /** 执行日志 JSON */
    private String logs;

    /** 错误信息 */
    private String errorMessage;

    /** 开始时间 */
    private String startedAt;

    /** 结束时间 */
    private String finishedAt;

    /** 执行耗时(毫秒) */
    private Long duration;

    /** 执行者 ID */
    private Long executorId;

    /** 触发类型: manual, webhook, schedule */
    private String triggerType;
}
