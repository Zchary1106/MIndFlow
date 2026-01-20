package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 代码助手代理
 * 支持代码生成、代码解释、代码审查、Bug修复建议
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CodeAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;

    @Override
    public String getName() {
        return "Code Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.CODE_AGENT;
    }

    @Override
    public String getDescription() {
        return "智能代码助手，支持代码生成、解释、审查、重构和Bug修复";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        if (task.getTargetAgentType() == AgentType.CODE_AGENT) {
            return true;
        }
        String input = task.getInput().toLowerCase();
        return input.contains("代码") || input.contains("code") ||
               input.contains("编程") || input.contains("函数") ||
               input.contains("实现") || input.contains("bug") ||
               input.contains("重构") || input.contains("优化代码");
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "代码生成",
            "代码解释",
            "代码审查",
            "Bug修复",
            "代码重构",
            "单元测试生成"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();
        
        int step = 0;
        
        try {
            String input = task.getInput();
            
            // Step 1: 分析代码任务类型
            updateStatus(AgentStatus.THINKING);
            CodeTaskType taskType = analyzeCodeTask(input);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("分析代码任务类型")
                .action("analyze_task")
                .actionInput(input)
                .observation("任务类型: " + taskType.name())
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 2: 提取代码或需求
            String codeOrRequirement = extractCodeOrRequirement(input);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("提取代码或需求内容")
                .action("extract_content")
                .actionInput(input.substring(0, Math.min(100, input.length())))
                .observation("内容提取完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 3: 执行代码任务
            updateStatus(AgentStatus.RUNNING);
            String output = executeCodeTask(taskType, codeOrRequirement, input);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("执行代码任务: " + taskType.description)
                .action(taskType.name().toLowerCase())
                .actionInput("...")
                .observation("任务完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            result.setSuccess(true);
            result.setOutput(output);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
        } catch (Exception e) {
            log.error("Code Agent execution failed", e);
            result.setSuccess(false);
            result.setError("代码任务执行失败: " + e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    /**
     * 分析代码任务类型
     */
    private CodeTaskType analyzeCodeTask(String input) {
        String lowerInput = input.toLowerCase();
        
        if (lowerInput.contains("生成") || lowerInput.contains("写一个") || 
            lowerInput.contains("实现") || lowerInput.contains("创建")) {
            return CodeTaskType.GENERATE;
        } else if (lowerInput.contains("解释") || lowerInput.contains("什么意思") ||
                   lowerInput.contains("explain")) {
            return CodeTaskType.EXPLAIN;
        } else if (lowerInput.contains("审查") || lowerInput.contains("review") ||
                   lowerInput.contains("检查")) {
            return CodeTaskType.REVIEW;
        } else if (lowerInput.contains("bug") || lowerInput.contains("修复") ||
                   lowerInput.contains("错误") || lowerInput.contains("fix")) {
            return CodeTaskType.FIX_BUG;
        } else if (lowerInput.contains("重构") || lowerInput.contains("优化") ||
                   lowerInput.contains("refactor")) {
            return CodeTaskType.REFACTOR;
        } else if (lowerInput.contains("测试") || lowerInput.contains("test")) {
            return CodeTaskType.GENERATE_TEST;
        }
        
        return CodeTaskType.GENERATE;
    }

    /**
     * 提取代码或需求
     */
    private String extractCodeOrRequirement(String input) {
        // 尝试提取代码块
        if (input.contains("```")) {
            int start = input.indexOf("```");
            int end = input.lastIndexOf("```");
            if (end > start) {
                return input.substring(start, end + 3);
            }
        }
        return input;
    }

    /**
     * 执行代码任务
     */
    private String executeCodeTask(CodeTaskType taskType, String content, String fullInput) {
        String prompt = buildPrompt(taskType, content, fullInput);
        
        try {
            String response = aiServiceClient.chat(prompt);
            return formatCodeResponse(taskType, response);
        } catch (Exception e) {
            log.warn("AI service call failed", e);
            return "代码助手服务暂时不可用，请稍后重试。";
        }
    }

    /**
     * 构建提示词
     */
    private String buildPrompt(CodeTaskType taskType, String content, String fullInput) {
        return switch (taskType) {
            case GENERATE -> String.format("""
                你是一个专业的软件开发工程师。请根据以下需求生成代码。
                
                需求：%s
                
                要求：
                1. 代码要规范、可读性强
                2. 添加必要的注释
                3. 考虑边界情况和错误处理
                4. 使用最佳实践
                
                请生成代码：
                """, fullInput);
                
            case EXPLAIN -> String.format("""
                你是一个编程导师。请详细解释以下代码的功能和工作原理。
                
                代码：
                %s
                
                请从以下几个方面解释：
                1. 代码的整体功能
                2. 关键逻辑的详细说明
                3. 使用的设计模式或算法
                4. 潜在的注意事项
                """, content);
                
            case REVIEW -> String.format("""
                你是一个资深代码审查员。请对以下代码进行审查。
                
                代码：
                %s
                
                请从以下方面进行审查：
                1. 代码质量和可读性
                2. 潜在的Bug或问题
                3. 性能考虑
                4. 安全隐患
                5. 改进建议
                """, content);
                
            case FIX_BUG -> String.format("""
                你是一个Bug修复专家。请分析并修复以下代码中的问题。
                
                问题描述和代码：
                %s
                
                请：
                1. 分析Bug的原因
                2. 提供修复后的代码
                3. 解释修复方案
                """, fullInput);
                
            case REFACTOR -> String.format("""
                你是一个代码重构专家。请重构以下代码以提高质量。
                
                代码：
                %s
                
                重构目标：
                1. 提高可读性
                2. 减少代码重复
                3. 优化性能
                4. 遵循设计原则
                
                请提供重构后的代码和说明：
                """, content);
                
            case GENERATE_TEST -> String.format("""
                你是一个测试工程师。请为以下代码生成单元测试。
                
                代码：
                %s
                
                要求：
                1. 覆盖主要功能
                2. 包含边界情况测试
                3. 包含异常情况测试
                4. 使用适当的测试框架
                """, content);
        };
    }

    /**
     * 格式化代码响应
     */
    private String formatCodeResponse(CodeTaskType taskType, String response) {
        StringBuilder sb = new StringBuilder();
        sb.append("## ").append(taskType.description).append("\n\n");
        sb.append(response);
        return sb.toString();
    }

    /**
     * 代码任务类型
     */
    private enum CodeTaskType {
        GENERATE("代码生成"),
        EXPLAIN("代码解释"),
        REVIEW("代码审查"),
        FIX_BUG("Bug修复"),
        REFACTOR("代码重构"),
        GENERATE_TEST("测试生成");

        final String description;

        CodeTaskType(String description) {
            this.description = description;
        }
    }
}
