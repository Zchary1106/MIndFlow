package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.Workflow;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工作流 Mapper
 */
@Mapper
public interface WorkflowMapper extends BaseMapper<Workflow> {
}
