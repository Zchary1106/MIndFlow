package com.enterprise.knowledge.agent.core;

import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import lombok.extern.slf4j.Slf4j;

import java.util.UUID;

/**
 * 抽象 Agent 基类
 * 提供通用的 Agent 实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
public abstract class AbstractAgent implements Agent {

    protected String id;
    protected AgentContext context;
    protected AgentStatus status = AgentStatus.IDLE;

    public AbstractAgent() {
        this.id = UUID.randomUUID().toString();
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public AgentStatus getStatus() {
        return status;
    }

    @Override
    public void initialize(AgentContext context) {
        this.context = context;
        this.status = AgentStatus.IDLE;
        log.info("Agent [{}] initialized: {}", getName(), getId());
    }

    @Override
    public AgentResult execute(AgentTask task) {
        long startTime = System.currentTimeMillis();
        try {
            log.info("Agent [{}] starting task: {}", getName(), task.getTaskId());
            this.status = AgentStatus.RUNNING;
            
            // 执行具体任务
            AgentResult result = doExecute(task);
            
            // 记录执行时间
            result.setExecutionTime(System.currentTimeMillis() - startTime);
            
            this.status = result.isSuccess() ? AgentStatus.COMPLETED : AgentStatus.ERROR;
            log.info("Agent [{}] completed task: {}, success={}, time={}ms", 
                getName(), task.getTaskId(), result.isSuccess(), result.getExecutionTime());
            
            return result;
        } catch (Exception e) {
            log.error("Agent [{}] task failed: {}", getName(), task.getTaskId(), e);
            this.status = AgentStatus.ERROR;
            
            AgentResult result = AgentResult.failure(task.getTaskId(), e.getMessage());
            result.setExecutionTime(System.currentTimeMillis() - startTime);
            return result;
        }
    }

    /**
     * 具体执行逻辑，由子类实现
     */
    protected abstract AgentResult doExecute(AgentTask task);

    @Override
    public void stop() {
        this.status = AgentStatus.STOPPED;
        log.info("Agent [{}] stopped: {}", getName(), getId());
    }

    /**
     * 更新状态
     */
    protected void updateStatus(AgentStatus newStatus) {
        this.status = newStatus;
    }
}
