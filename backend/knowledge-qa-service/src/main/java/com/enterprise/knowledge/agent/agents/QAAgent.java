package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.agent.tool.KnowledgeSearchTool;
import com.enterprise.knowledge.agent.tool.Tool;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 问答代理
 * 基于知识库回答用户问题，支持 RAG (检索增强生成)
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QAAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final KnowledgeSearchTool knowledgeSearchTool;

    @Override
    public String getName() {
        return "QA Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.QA_AGENT;
    }

    @Override
    public String getDescription() {
        return "智能问答代理，基于知识库回答用户问题，支持多轮对话和上下文理解";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        return task.getTargetAgentType() == AgentType.QA_AGENT || 
               task.getInput().contains("?") || 
               task.getInput().contains("？");
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "知识库问答",
            "多轮对话",
            "上下文理解",
            "文档引用",
            "答案溯源"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();
        
        int step = 0;
        
        try {
            // Step 1: 理解问题
            updateStatus(AgentStatus.THINKING);
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("分析用户问题: " + task.getInput())
                .action("analyze_question")
                .actionInput(task.getInput())
                .observation("问题类型: 知识查询")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 2: 搜索相关知识
            updateStatus(AgentStatus.RUNNING);
            Map<String, Object> searchParams = new HashMap<>();
            searchParams.put("query", task.getInput());
            searchParams.put("top_k", 5);
            
            Tool.ToolResult searchResult = knowledgeSearchTool.execute(searchParams);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("需要搜索知识库获取相关信息")
                .action("knowledge_search")
                .actionInput(task.getInput())
                .observation(searchResult.getOutput())
                .timestamp(System.currentTimeMillis())
                .build());
            
            result.addToolUsage(AgentResult.ToolUsage.builder()
                .toolName("knowledge_search")
                .input(task.getInput())
                .output(searchResult.getOutput())
                .success(searchResult.isSuccess())
                .duration(searchResult.getDuration())
                .build());
            
            // Step 3: 生成回答
            updateStatus(AgentStatus.THINKING);
            String prompt = buildPrompt(task.getInput(), searchResult.getOutput());
            
            // 调用 LLM 生成回答
            String answer = generateAnswer(prompt);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("基于检索结果生成回答")
                .action("generate_answer")
                .actionInput(prompt)
                .observation("回答生成完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // 设置结果
            result.setSuccess(true);
            result.setOutput(answer);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
            // Token 使用统计 (模拟)
            result.setTokenUsage(AgentResult.TokenUsage.builder()
                .promptTokens(500)
                .completionTokens(200)
                .totalTokens(700)
                .build());
            
        } catch (Exception e) {
            log.error("QA Agent execution failed", e);
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    private String buildPrompt(String question, String context) {
        return String.format("""
            你是一个专业的知识问答助手。请基于以下知识库内容回答用户问题。
            
            知识库内容:
            %s
            
            用户问题: %s
            
            请提供准确、有帮助的回答。如果知识库中没有相关信息，请诚实说明。
            """, context, question);
    }

    private String generateAnswer(String prompt) {
        try {
            // 调用 AI 服务
            return aiServiceClient.chat(prompt);
        } catch (Exception e) {
            log.warn("AI service call failed, using fallback", e);
            return "根据知识库信息，我为您找到了相关内容。由于当前 AI 服务暂时不可用，请稍后重试或联系管理员。";
        }
    }
}
