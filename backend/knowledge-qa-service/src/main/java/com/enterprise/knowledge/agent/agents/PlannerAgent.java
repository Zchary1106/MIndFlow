package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.Agent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 规划代理
 * 负责任务分解和执行计划制定，可以协调其他 Agent
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlannerAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final List<Agent> availableAgents;

    @Override
    public String getName() {
        return "Planner Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.PLANNER_AGENT;
    }

    @Override
    public String getDescription() {
        return "规划代理，负责分解复杂任务、制定执行计划、协调多个 Agent 完成任务";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        if (task.getTargetAgentType() == AgentType.PLANNER_AGENT) {
            return true;
        }
        String input = task.getInput().toLowerCase();
        return input.contains("计划") || input.contains("规划") || 
               input.contains("分解") || input.contains("步骤") ||
               input.length() > 200; // 长任务描述可能需要规划
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "任务分解",
            "执行计划制定",
            "多 Agent 协调",
            "依赖分析",
            "进度监控"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();
        
        int step = 0;
        List<SubTask> subTasks = new ArrayList<>();
        
        try {
            // Step 1: 分析任务
            updateStatus(AgentStatus.THINKING);
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("分析复杂任务，确定是否需要分解")
                .action("analyze_complexity")
                .actionInput(task.getInput())
                .observation("任务需要分解为多个子任务")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 2: 分解任务
            subTasks = decomposeTask(task);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("将任务分解为子任务")
                .action("decompose_task")
                .actionInput(task.getInput())
                .observation(String.format("分解为 %d 个子任务", subTasks.size()))
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 3: 为每个子任务分配 Agent
            assignAgents(subTasks);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("为子任务分配合适的 Agent")
                .action("assign_agents")
                .actionInput("子任务列表")
                .observation("Agent 分配完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 4: 执行子任务 (顺序执行)
            updateStatus(AgentStatus.RUNNING);
            List<Map<String, Object>> taskResults = new ArrayList<>();
            
            for (SubTask subTask : subTasks) {
                Agent agent = findAgent(subTask.agentType);
                if (agent != null) {
                    AgentTask subAgentTask = AgentTask.builder()
                        .taskId(UUID.randomUUID().toString())
                        .targetAgentType(subTask.agentType)
                        .input(subTask.description)
                        .context(task.getContext())
                        .build();
                    
                    AgentResult subResult = agent.execute(subAgentTask);
                    
                    Map<String, Object> taskResult = new HashMap<>();
                    taskResult.put("task", subTask.description);
                    taskResult.put("agent", agent.getName());
                    taskResult.put("success", subResult.isSuccess());
                    taskResult.put("output", subResult.getOutput());
                    taskResults.add(taskResult);
                    
                    result.addThoughtStep(AgentResult.ThoughtStep.builder()
                        .step(++step)
                        .thought("执行子任务: " + subTask.description)
                        .action("execute_subtask")
                        .actionInput(subTask.description)
                        .observation(subResult.isSuccess() ? "成功" : "失败: " + subResult.getError())
                        .timestamp(System.currentTimeMillis())
                        .build());
                }
            }
            
            // Step 5: 汇总结果
            updateStatus(AgentStatus.THINKING);
            String summary = generateSummary(task.getInput(), taskResults);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("汇总所有子任务执行结果")
                .action("summarize_results")
                .actionInput("子任务结果")
                .observation("汇总完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            result.setSuccess(true);
            result.setOutput(summary);
            result.setData(taskResults);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
        } catch (Exception e) {
            log.error("Planner Agent execution failed", e);
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    private List<SubTask> decomposeTask(AgentTask task) {
        List<SubTask> subTasks = new ArrayList<>();
        
        // 简单的任务分解逻辑
        String input = task.getInput().toLowerCase();
        
        // 如果涉及搜索
        if (input.contains("搜索") || input.contains("查找") || input.contains("查询")) {
            subTasks.add(new SubTask("搜索相关信息", AgentType.SEARCH_AGENT, 1));
        }
        
        // 如果涉及分析
        if (input.contains("分析") || input.contains("统计")) {
            subTasks.add(new SubTask("执行数据分析", AgentType.ANALYSIS_AGENT, 2));
        }
        
        // 如果涉及摘要
        if (input.contains("摘要") || input.contains("总结")) {
            subTasks.add(new SubTask("生成摘要", AgentType.SUMMARY_AGENT, 3));
        }
        
        // 如果涉及问答
        if (input.contains("?") || input.contains("？") || input.contains("回答")) {
            subTasks.add(new SubTask("回答问题", AgentType.QA_AGENT, 4));
        }
        
        // 如果没有识别到具体任务，默认使用问答
        if (subTasks.isEmpty()) {
            subTasks.add(new SubTask("处理用户请求", AgentType.QA_AGENT, 1));
        }
        
        // 按优先级排序
        subTasks.sort(Comparator.comparingInt(t -> t.priority));
        
        return subTasks;
    }

    private void assignAgents(List<SubTask> subTasks) {
        for (SubTask subTask : subTasks) {
            Agent agent = findAgent(subTask.agentType);
            if (agent != null) {
                log.info("Assigned {} to task: {}", agent.getName(), subTask.description);
            }
        }
    }

    private Agent findAgent(AgentType type) {
        return availableAgents.stream()
            .filter(a -> a.getType() == type)
            .findFirst()
            .orElse(null);
    }

    private String generateSummary(String originalTask, List<Map<String, Object>> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 任务执行报告\n\n");
        sb.append("**原始任务**: ").append(originalTask).append("\n\n");
        sb.append("### 执行步骤\n\n");
        
        int i = 1;
        for (Map<String, Object> result : results) {
            sb.append(String.format("%d. **%s** (%s)\n", i++, result.get("task"), result.get("agent")));
            sb.append("   - 状态: ").append((Boolean) result.get("success") ? "✅ 成功" : "❌ 失败").append("\n");
            sb.append("   - 结果: ").append(result.get("output")).append("\n\n");
        }
        
        return sb.toString();
    }

    private static class SubTask {
        String description;
        AgentType agentType;
        int priority;
        
        SubTask(String description, AgentType agentType, int priority) {
            this.description = description;
            this.agentType = agentType;
            this.priority = priority;
        }
    }
}
