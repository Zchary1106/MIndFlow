package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.WorkflowExecution;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工作流执行记录 Mapper
 */
@Mapper
public interface WorkflowExecutionMapper extends BaseMapper<WorkflowExecution> {
}
