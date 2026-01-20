package com.enterprise.knowledge.domain.vo;

import lombok.Data;

/**
 * 工作流执行记录 VO
 */
@Data
public class WorkflowExecutionVO {

    private Long id;

    private Long workflowId;

    private String workflowName;

    private String status;

    private String inputData;

    private String outputData;

    private String logs;

    private String errorMessage;

    private String startedAt;

    private String finishedAt;

    private Long duration;

    private Long executorId;

    private String executorName;

    private String triggerType;

    private String createTime;
}
