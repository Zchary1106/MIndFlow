package com.enterprise.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.knowledge.domain.dto.WorkflowDTO;
import com.enterprise.knowledge.domain.dto.WorkflowExecuteDTO;
import com.enterprise.knowledge.domain.entity.Workflow;
import com.enterprise.knowledge.domain.entity.WorkflowExecution;
import com.enterprise.knowledge.domain.vo.WorkflowExecutionVO;
import com.enterprise.knowledge.domain.vo.WorkflowVO;
import com.enterprise.knowledge.mapper.WorkflowExecutionMapper;
import com.enterprise.knowledge.mapper.WorkflowMapper;
import com.enterprise.knowledge.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 工作流服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowServiceImpl implements WorkflowService {

    private final WorkflowMapper workflowMapper;
    private final WorkflowExecutionMapper executionMapper;
    
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    @Transactional
    public WorkflowVO create(WorkflowDTO dto, Long userId) {
        Workflow workflow = new Workflow();
        BeanUtils.copyProperties(dto, workflow);
        workflow.setCreatorId(userId);
        workflow.setVersion(1);
        workflow.setStatus("draft");
        workflow.setRunCount(0);
        workflow.setDeleted(0);
        
        workflowMapper.insert(workflow);
        
        return toVO(workflow);
    }

    @Override
    @Transactional
    public WorkflowVO update(WorkflowDTO dto, Long userId) {
        Workflow workflow = workflowMapper.selectById(dto.getId());
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        if (!workflow.getCreatorId().equals(userId)) {
            throw new BusinessException("无权修改此工作流");
        }
        
        BeanUtils.copyProperties(dto, workflow);
        workflow.setVersion(workflow.getVersion() + 1);
        
        workflowMapper.updateById(workflow);
        
        return toVO(workflow);
    }

    @Override
    public WorkflowVO getById(Long id) {
        Workflow workflow = workflowMapper.selectById(id);
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        return toVO(workflow);
    }

    @Override
    public IPage<WorkflowVO> page(int pageNum, int pageSize, String keyword, String status, Long userId) {
        LambdaQueryWrapper<Workflow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Workflow::getDeleted, 0);
        
        if (userId != null) {
            wrapper.eq(Workflow::getCreatorId, userId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                .like(Workflow::getName, keyword)
                .or()
                .like(Workflow::getDescription, keyword)
            );
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Workflow::getStatus, status);
        }
        
        wrapper.orderByDesc(Workflow::getUpdateTime);
        
        Page<Workflow> page = workflowMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        
        return page.convert(this::toVO);
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId) {
        Workflow workflow = workflowMapper.selectById(id);
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        if (!workflow.getCreatorId().equals(userId)) {
            throw new BusinessException("无权删除此工作流");
        }
        
        workflow.setDeleted(1);
        workflowMapper.updateById(workflow);
    }

    @Override
    @Transactional
    public WorkflowVO publish(Long id, Long userId) {
        Workflow workflow = workflowMapper.selectById(id);
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        if (!workflow.getCreatorId().equals(userId)) {
            throw new BusinessException("无权发布此工作流");
        }
        
        workflow.setStatus("published");
        workflowMapper.updateById(workflow);
        
        return toVO(workflow);
    }

    @Override
    @Transactional
    public WorkflowVO archive(Long id, Long userId) {
        Workflow workflow = workflowMapper.selectById(id);
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        if (!workflow.getCreatorId().equals(userId)) {
            throw new BusinessException("无权归档此工作流");
        }
        
        workflow.setStatus("archived");
        workflowMapper.updateById(workflow);
        
        return toVO(workflow);
    }

    @Override
    @Transactional
    public WorkflowExecutionVO execute(WorkflowExecuteDTO dto, Long userId) {
        Workflow workflow = workflowMapper.selectById(dto.getWorkflowId());
        if (workflow == null) {
            throw new BusinessException("工作流不存在");
        }
        
        // 创建执行记录
        WorkflowExecution execution = new WorkflowExecution();
        execution.setWorkflowId(dto.getWorkflowId());
        execution.setInputData(dto.getInputData());
        execution.setTriggerType(dto.getTriggerType() != null ? dto.getTriggerType() : "manual");
        execution.setExecutorId(userId);
        execution.setStatus("pending");
        execution.setStartedAt(LocalDateTime.now().format(FORMATTER));
        
        executionMapper.insert(execution);
        
        // 更新工作流执行信息
        workflow.setRunCount(workflow.getRunCount() + 1);
        workflow.setLastRunAt(LocalDateTime.now().format(FORMATTER));
        workflowMapper.updateById(workflow);
        
        // TODO: 异步执行工作流
        // 这里可以使用消息队列或线程池来异步执行
        
        return toExecutionVO(execution, workflow.getName());
    }

    @Override
    public WorkflowExecutionVO getExecution(Long executionId) {
        WorkflowExecution execution = executionMapper.selectById(executionId);
        if (execution == null) {
            throw new BusinessException("执行记录不存在");
        }
        
        Workflow workflow = workflowMapper.selectById(execution.getWorkflowId());
        String workflowName = workflow != null ? workflow.getName() : "未知工作流";
        
        return toExecutionVO(execution, workflowName);
    }

    @Override
    public IPage<WorkflowExecutionVO> pageExecutions(Long workflowId, int pageNum, int pageSize) {
        LambdaQueryWrapper<WorkflowExecution> wrapper = new LambdaQueryWrapper<>();
        if (workflowId != null) {
            wrapper.eq(WorkflowExecution::getWorkflowId, workflowId);
        }
        wrapper.orderByDesc(WorkflowExecution::getCreateTime);
        
        Page<WorkflowExecution> page = executionMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        
        // 获取工作流名称
        return page.convert(e -> {
            Workflow workflow = workflowMapper.selectById(e.getWorkflowId());
            String name = workflow != null ? workflow.getName() : "未知工作流";
            return toExecutionVO(e, name);
        });
    }

    @Override
    @Transactional
    public WorkflowVO copy(Long id, Long userId) {
        Workflow original = workflowMapper.selectById(id);
        if (original == null) {
            throw new BusinessException("工作流不存在");
        }
        
        Workflow copy = new Workflow();
        BeanUtils.copyProperties(original, copy);
        copy.setId(null);
        copy.setName(original.getName() + " (副本)");
        copy.setCreatorId(userId);
        copy.setVersion(1);
        copy.setStatus("draft");
        copy.setRunCount(0);
        copy.setLastRunAt(null);
        copy.setDeleted(0);
        
        workflowMapper.insert(copy);
        
        return toVO(copy);
    }
    
    private WorkflowVO toVO(Workflow entity) {
        WorkflowVO vo = new WorkflowVO();
        BeanUtils.copyProperties(entity, vo);
        // TODO: 设置创建者名称
        return vo;
    }
    
    private WorkflowExecutionVO toExecutionVO(WorkflowExecution entity, String workflowName) {
        WorkflowExecutionVO vo = new WorkflowExecutionVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setWorkflowName(workflowName);
        // TODO: 设置执行者名称
        return vo;
    }
}
