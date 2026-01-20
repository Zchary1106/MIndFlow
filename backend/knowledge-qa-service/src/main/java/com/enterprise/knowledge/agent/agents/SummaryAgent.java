package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.agent.tool.DocumentSummaryTool;
import com.enterprise.knowledge.agent.tool.Tool;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 摘要代理
 * 生成文档摘要和要点提取
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SummaryAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final DocumentSummaryTool documentSummaryTool;

    @Override
    public String getName() {
        return "Summary Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.SUMMARY_AGENT;
    }

    @Override
    public String getDescription() {
        return "文档摘要代理，能够生成文档摘要、提取关键要点、生成内容大纲";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        if (task.getTargetAgentType() == AgentType.SUMMARY_AGENT) {
            return true;
        }
        String input = task.getInput().toLowerCase();
        return input.contains("摘要") || input.contains("总结") || 
               input.contains("概括") || input.contains("要点");
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "文档摘要生成",
            "要点提取",
            "内容大纲",
            "关键词提取",
            "多文档摘要"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();
        
        int step = 0;
        
        try {
            // 获取文档 ID
            Long documentId = task.getParam("document_id", Long.class);
            String content = task.getParamAsString("content");
            String style = task.getParamAsString("style");
            if (style == null) style = "brief";
            
            // Step 1: 分析任务
            updateStatus(AgentStatus.THINKING);
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("分析摘要任务需求")
                .action("analyze_task")
                .actionInput(task.getInput())
                .observation(String.format("文档ID: %s, 风格: %s", documentId, style))
                .timestamp(System.currentTimeMillis())
                .build());
            
            String summary;
            
            if (documentId != null) {
                // Step 2: 使用工具获取文档摘要
                updateStatus(AgentStatus.RUNNING);
                Map<String, Object> params = new HashMap<>();
                params.put("document_id", documentId);
                params.put("style", style);
                params.put("max_length", 500);
                
                Tool.ToolResult toolResult = documentSummaryTool.execute(params);
                
                result.addThoughtStep(AgentResult.ThoughtStep.builder()
                    .step(++step)
                    .thought("获取文档内容并生成摘要")
                    .action("document_summary")
                    .actionInput(params.toString())
                    .observation(toolResult.getOutput())
                    .timestamp(System.currentTimeMillis())
                    .build());
                
                result.addToolUsage(AgentResult.ToolUsage.builder()
                    .toolName("document_summary")
                    .input(params.toString())
                    .output(toolResult.getOutput())
                    .success(toolResult.isSuccess())
                    .duration(toolResult.getDuration())
                    .build());
                
                summary = toolResult.getOutput();
            } else if (content != null) {
                // 直接对内容进行摘要
                updateStatus(AgentStatus.THINKING);
                summary = generateSummary(content, style);
                
                result.addThoughtStep(AgentResult.ThoughtStep.builder()
                    .step(++step)
                    .thought("对提供的内容生成摘要")
                    .action("generate_summary")
                    .actionInput("content length: " + content.length())
                    .observation("摘要生成完成")
                    .timestamp(System.currentTimeMillis())
                    .build());
            } else {
                // 对用户输入进行摘要
                summary = generateSummary(task.getInput(), style);
                
                result.addThoughtStep(AgentResult.ThoughtStep.builder()
                    .step(++step)
                    .thought("对用户输入内容生成摘要")
                    .action("generate_summary")
                    .actionInput(task.getInput())
                    .observation("摘要生成完成")
                    .timestamp(System.currentTimeMillis())
                    .build());
            }
            
            result.setSuccess(true);
            result.setOutput(summary);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
        } catch (Exception e) {
            log.error("Summary Agent execution failed", e);
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    private String generateSummary(String content, String style) {
        try {
            String styleInstruction = switch (style) {
                case "detailed" -> "请生成详细的摘要，包含主要观点和支撑细节";
                case "bullet_points" -> "请以要点列表的形式生成摘要";
                default -> "请生成简洁的摘要，突出核心内容";
            };
            
            String prompt = String.format("""
                你是一个专业的文档摘要专家。%s
                
                原文内容:
                %s
                
                请生成摘要:
                """, styleInstruction, content);
            
            return aiServiceClient.chat(prompt);
        } catch (Exception e) {
            log.warn("AI service call failed, using fallback", e);
            return "摘要生成服务暂时不可用，请稍后重试。";
        }
    }
}
