package com.enterprise.knowledge.agent.engine;

import com.enterprise.knowledge.agent.core.Agent;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Agent 执行引擎
 * 负责管理和调度所有 Agent 的执行
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class AgentExecutor {

    private final Map<AgentType, Agent> agentRegistry = new ConcurrentHashMap<>();
    private final ExecutorService executorService;
    private final Map<String, AgentTask> runningTasks = new ConcurrentHashMap<>();

    public AgentExecutor(List<Agent> agents) {
        // 注册所有 Agent
        for (Agent agent : agents) {
            registerAgent(agent);
        }
        
        // 创建线程池
        this.executorService = new ThreadPoolExecutor(
            4, 16, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(100),
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
        
        log.info("AgentExecutor initialized with {} agents", agentRegistry.size());
    }

    /**
     * 注册 Agent
     */
    public void registerAgent(Agent agent) {
        agentRegistry.put(agent.getType(), agent);
        log.info("Registered agent: {} ({})", agent.getName(), agent.getType());
    }

    /**
     * 获取 Agent
     */
    public Agent getAgent(AgentType type) {
        return agentRegistry.get(type);
    }

    /**
     * 获取所有 Agent
     */
    public Collection<Agent> getAllAgents() {
        return agentRegistry.values();
    }

    /**
     * 同步执行任务
     */
    public AgentResult execute(AgentTask task) {
        Agent agent = selectAgent(task);
        if (agent == null) {
            return AgentResult.failure(task.getTaskId(), "No suitable agent found for task");
        }
        
        // 初始化上下文
        if (task.getContext() == null) {
            task.setContext(AgentContext.builder().build());
        }
        agent.initialize(task.getContext());
        
        // 记录运行中的任务
        runningTasks.put(task.getTaskId(), task);
        
        try {
            return agent.execute(task);
        } finally {
            runningTasks.remove(task.getTaskId());
        }
    }

    /**
     * 异步执行任务
     */
    public CompletableFuture<AgentResult> executeAsync(AgentTask task) {
        return CompletableFuture.supplyAsync(() -> execute(task), executorService);
    }

    /**
     * 批量执行任务 (并行)
     */
    public List<AgentResult> executeBatch(List<AgentTask> tasks) {
        List<CompletableFuture<AgentResult>> futures = tasks.stream()
            .map(this::executeAsync)
            .collect(Collectors.toList());
        
        return futures.stream()
            .map(CompletableFuture::join)
            .collect(Collectors.toList());
    }

    /**
     * 选择合适的 Agent
     */
    private Agent selectAgent(AgentTask task) {
        // 如果指定了 Agent 类型
        if (task.getTargetAgentType() != null) {
            Agent agent = agentRegistry.get(task.getTargetAgentType());
            if (agent != null && agent.canHandle(task)) {
                return agent;
            }
        }
        
        // 自动选择能处理该任务的 Agent
        for (Agent agent : agentRegistry.values()) {
            if (agent.canHandle(task)) {
                return agent;
            }
        }
        
        return null;
    }

    /**
     * 停止任务
     */
    public boolean stopTask(String taskId) {
        AgentTask task = runningTasks.get(taskId);
        if (task != null && task.getTargetAgentType() != null) {
            Agent agent = agentRegistry.get(task.getTargetAgentType());
            if (agent != null) {
                agent.stop();
                runningTasks.remove(taskId);
                return true;
            }
        }
        return false;
    }

    /**
     * 获取运行中的任务
     */
    public Collection<AgentTask> getRunningTasks() {
        return runningTasks.values();
    }

    /**
     * 获取 Agent 信息列表
     */
    public List<Map<String, Object>> getAgentInfoList() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Agent agent : agentRegistry.values()) {
            Map<String, Object> info = new HashMap<>();
            info.put("id", agent.getId());
            info.put("name", agent.getName());
            info.put("type", agent.getType().getCode());
            info.put("typeName", agent.getType().getName());
            info.put("description", agent.getDescription());
            info.put("capabilities", agent.getCapabilities());
            info.put("status", agent.getStatus().getCode());
            list.add(info);
        }
        return list;
    }

    /**
     * 关闭执行器
     */
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("AgentExecutor shutdown");
    }
}
