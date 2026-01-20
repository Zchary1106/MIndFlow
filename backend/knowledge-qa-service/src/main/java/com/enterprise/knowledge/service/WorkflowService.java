package com.enterprise.knowledge.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.enterprise.knowledge.domain.dto.WorkflowDTO;
import com.enterprise.knowledge.domain.dto.WorkflowExecuteDTO;
import com.enterprise.knowledge.domain.vo.WorkflowExecutionVO;
import com.enterprise.knowledge.domain.vo.WorkflowVO;

/**
 * 工作流服务接口
 */
public interface WorkflowService {

    /**
     * 创建工作流
     */
    WorkflowVO create(WorkflowDTO dto, Long userId);

    /**
     * 更新工作流
     */
    WorkflowVO update(WorkflowDTO dto, Long userId);

    /**
     * 获取工作流详情
     */
    WorkflowVO getById(Long id);

    /**
     * 分页查询工作流列表
     */
    IPage<WorkflowVO> page(int pageNum, int pageSize, String keyword, String status, Long userId);

    /**
     * 删除工作流
     */
    void delete(Long id, Long userId);

    /**
     * 发布工作流
     */
    WorkflowVO publish(Long id, Long userId);

    /**
     * 归档工作流
     */
    WorkflowVO archive(Long id, Long userId);

    /**
     * 执行工作流
     */
    WorkflowExecutionVO execute(WorkflowExecuteDTO dto, Long userId);

    /**
     * 获取执行记录
     */
    WorkflowExecutionVO getExecution(Long executionId);

    /**
     * 分页查询执行记录
     */
    IPage<WorkflowExecutionVO> pageExecutions(Long workflowId, int pageNum, int pageSize);

    /**
     * 复制工作流
     */
    WorkflowVO copy(Long id, Long userId);
}
