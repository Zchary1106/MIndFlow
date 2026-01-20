package com.enterprise.scheduler.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Workflow Process Message
 * Sent when a workflow step needs to be processed
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowProcessMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Workflow instance ID */
    private Long workflowInstanceId;

    /** Workflow definition ID */
    private Long workflowId;

    /** Workflow name */
    private String workflowName;

    /** Current step ID */
    private String currentStepId;

    /** Current step name */
    private String currentStepName;

    /** Step type: AI_TASK, MANUAL_APPROVAL, NOTIFICATION, CONDITION, PARALLEL */
    private String stepType;

    /** Step configuration */
    private Map<String, Object> stepConfig;

    /** Input data for this step */
    private Map<String, Object> inputData;

    /** Previous step results */
    private Map<String, Object> previousResults;

    /** Assignees for manual steps */
    private List<Long> assignees;

    /** Creator/initiator ID */
    private Long initiatorId;

    /** Message creation time */
    private LocalDateTime createdAt;

    public static WorkflowProcessMessage create(Long workflowInstanceId, Long workflowId,
            String workflowName, String stepId, String stepName, String stepType,
            Map<String, Object> stepConfig, Long initiatorId) {
        return WorkflowProcessMessage.builder()
                .workflowInstanceId(workflowInstanceId)
                .workflowId(workflowId)
                .workflowName(workflowName)
                .currentStepId(stepId)
                .currentStepName(stepName)
                .stepType(stepType)
                .stepConfig(stepConfig)
                .initiatorId(initiatorId)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
