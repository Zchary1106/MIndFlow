package com.enterprise.knowledge.agent.service;

import com.enterprise.knowledge.agent.core.Agent;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.engine.AgentExecutor;
import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Agent 服务
 * 提供 Agent 相关的业务操作
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentExecutor agentExecutor;

    /**
     * 执行 Agent 任务
     */
    public AgentResult executeTask(String input, String agentType, Long userId, Map<String, Object> params) {
        AgentTask task = AgentTask.builder()
            .taskId(UUID.randomUUID().toString())
            .input(input)
            .targetAgentType(agentType != null ? AgentType.fromCode(agentType) : null)
            .params(params != null ? params : new HashMap<>())
            .context(AgentContext.builder()
                .sessionId(UUID.randomUUID().toString())
                .userId(userId)
                .build())
            .build();
        
        return agentExecutor.execute(task);
    }

    /**
     * 异步执行 Agent 任务
     */
    public CompletableFuture<AgentResult> executeTaskAsync(String input, String agentType, 
            Long userId, Map<String, Object> params) {
        AgentTask task = AgentTask.builder()
            .taskId(UUID.randomUUID().toString())
            .input(input)
            .targetAgentType(agentType != null ? AgentType.fromCode(agentType) : null)
            .params(params != null ? params : new HashMap<>())
            .context(AgentContext.builder()
                .sessionId(UUID.randomUUID().toString())
                .userId(userId)
                .build())
            .build();
        
        return agentExecutor.executeAsync(task);
    }

    /**
     * 智能对话 - 自动选择 Agent
     */
    public AgentResult chat(String message, Long userId, String sessionId, 
            List<AgentContext.ChatMessage> history) {
        AgentTask task = AgentTask.builder()
            .taskId(UUID.randomUUID().toString())
            .input(message)
            .context(AgentContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .chatHistory(history)
                .enableMemory(true)
                .build())
            .build();
        
        return agentExecutor.execute(task);
    }

    /**
     * 获取所有 Agent 信息
     */
    public List<Map<String, Object>> listAgents() {
        return agentExecutor.getAgentInfoList();
    }

    /**
     * 获取 Agent 详情
     */
    public Map<String, Object> getAgentDetail(String agentType) {
        Agent agent = agentExecutor.getAgent(AgentType.fromCode(agentType));
        if (agent == null) {
            return null;
        }
        
        Map<String, Object> detail = new HashMap<>();
        detail.put("id", agent.getId());
        detail.put("name", agent.getName());
        detail.put("type", agent.getType().getCode());
        detail.put("typeName", agent.getType().getName());
        detail.put("description", agent.getDescription());
        detail.put("capabilities", agent.getCapabilities());
        detail.put("status", agent.getStatus().getCode());
        detail.put("statusName", agent.getStatus().getName());
        
        return detail;
    }

    /**
     * 获取 Agent 类型列表
     */
    public List<Map<String, String>> listAgentTypes() {
        List<Map<String, String>> types = new ArrayList<>();
        for (AgentType type : AgentType.values()) {
            Map<String, String> typeInfo = new HashMap<>();
            typeInfo.put("code", type.getCode());
            typeInfo.put("name", type.getName());
            typeInfo.put("description", type.getDescription());
            types.add(typeInfo);
        }
        return types;
    }

    /**
     * 停止正在执行的任务
     */
    public boolean stopTask(String taskId) {
        return agentExecutor.stopTask(taskId);
    }

    /**
     * 获取运行中的任务列表
     */
    public List<Map<String, Object>> getRunningTasks() {
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (AgentTask task : agentExecutor.getRunningTasks()) {
            Map<String, Object> taskInfo = new HashMap<>();
            taskInfo.put("taskId", task.getTaskId());
            taskInfo.put("input", task.getInput());
            taskInfo.put("agentType", task.getTargetAgentType() != null ? 
                task.getTargetAgentType().getCode() : "auto");
            taskInfo.put("createdAt", task.getCreatedAt());
            tasks.add(taskInfo);
        }
        return tasks;
    }
}
