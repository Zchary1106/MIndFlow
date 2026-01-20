package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.enterprise.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 工作流实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("workflow")
public class Workflow extends BaseEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 工作流名称 */
    private String name;

    /** 工作流描述 */
    private String description;

    /** 工作流图标 */
    private String icon;

    /** 节点 JSON 数据 */
    private String nodes;

    /** 边 JSON 数据 */
    private String edges;

    /** 全局变量 JSON */
    private String variables;

    /** 状态: draft, published, archived */
    private String status;

    /** 版本号 */
    private Integer version;

    /** 创建者 ID */
    private Long creatorId;

    /** 最后执行时间 */
    private String lastRunAt;

    /** 执行次数 */
    private Integer runCount;

    @TableLogic
    private Integer deleted;
}
