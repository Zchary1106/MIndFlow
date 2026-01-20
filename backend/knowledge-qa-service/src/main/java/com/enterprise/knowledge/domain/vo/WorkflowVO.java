package com.enterprise.knowledge.domain.vo;

import lombok.Data;
import java.util.List;

/**
 * 工作流 VO
 */
@Data
public class WorkflowVO {

    private Long id;

    private String name;

    private String description;

    private String icon;

    /** 节点 JSON 数据 */
    private String nodes;

    /** 边 JSON 数据 */
    private String edges;

    /** 全局变量 JSON */
    private String variables;

    private String status;

    private Integer version;

    private Long creatorId;

    private String creatorName;

    private String lastRunAt;

    private Integer runCount;

    private String createTime;

    private String updateTime;
}
