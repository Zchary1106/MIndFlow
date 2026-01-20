package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.agent.tool.DataAnalysisTool;
import com.enterprise.knowledge.agent.tool.Tool;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据分析代理
 * 执行数据分析任务，生成分析报告
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final DataAnalysisTool dataAnalysisTool;

    @Override
    public String getName() {
        return "Analysis Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.ANALYSIS_AGENT;
    }

    @Override
    public String getDescription() {
        return "数据分析代理，能够分析各类数据、识别趋势、检测异常并生成分析报告";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        if (task.getTargetAgentType() == AgentType.ANALYSIS_AGENT) {
            return true;
        }
        String input = task.getInput().toLowerCase();
        return input.contains("分析") || input.contains("统计") || 
               input.contains("报告") || input.contains("趋势");
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "数据统计分析",
            "趋势识别",
            "异常检测",
            "对比分析",
            "报告生成"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();
        
        int step = 0;
        
        try {
            // Step 1: 解析分析需求
            updateStatus(AgentStatus.THINKING);
            AnalysisRequest request = parseAnalysisRequest(task);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("解析用户分析需求")
                .action("parse_request")
                .actionInput(task.getInput())
                .observation(String.format("分析类型: %s, 数据源: %s, 时间范围: %s",
                    request.analysisType, request.dataSource, request.timeRange))
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 2: 执行数据分析
            updateStatus(AgentStatus.RUNNING);
            Map<String, Object> params = new HashMap<>();
            params.put("analysis_type", request.analysisType);
            params.put("data_source", request.dataSource);
            params.put("time_range", request.timeRange);
            
            Tool.ToolResult analysisResult = dataAnalysisTool.execute(params);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("执行数据分析")
                .action("data_analysis")
                .actionInput(params.toString())
                .observation(analysisResult.getOutput())
                .timestamp(System.currentTimeMillis())
                .build());
            
            result.addToolUsage(AgentResult.ToolUsage.builder()
                .toolName("data_analysis")
                .input(params.toString())
                .output(analysisResult.getOutput())
                .success(analysisResult.isSuccess())
                .duration(analysisResult.getDuration())
                .build());
            
            // Step 3: 生成分析报告
            updateStatus(AgentStatus.THINKING);
            String report = generateReport(task.getInput(), analysisResult.getOutput());
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("基于分析结果生成报告")
                .action("generate_report")
                .actionInput(analysisResult.getOutput())
                .observation("报告生成完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            result.setSuccess(true);
            result.setOutput(report);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
        } catch (Exception e) {
            log.error("Analysis Agent execution failed", e);
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    private AnalysisRequest parseAnalysisRequest(AgentTask task) {
        AnalysisRequest request = new AnalysisRequest();
        String input = task.getInput().toLowerCase();
        
        // 解析分析类型
        if (input.contains("趋势")) {
            request.analysisType = "trend";
        } else if (input.contains("异常")) {
            request.analysisType = "anomaly";
        } else if (input.contains("对比")) {
            request.analysisType = "comparison";
        } else {
            request.analysisType = "statistics";
        }
        
        // 解析数据源
        if (input.contains("文档")) {
            request.dataSource = "documents";
        } else if (input.contains("问答") || input.contains("qa")) {
            request.dataSource = "qa_history";
        } else if (input.contains("任务")) {
            request.dataSource = "tasks";
        } else if (input.contains("用户")) {
            request.dataSource = "users";
        } else {
            request.dataSource = "documents";
        }
        
        // 解析时间范围
        if (input.contains("今日") || input.contains("今天")) {
            request.timeRange = "today";
        } else if (input.contains("本周") || input.contains("一周")) {
            request.timeRange = "week";
        } else if (input.contains("季度")) {
            request.timeRange = "quarter";
        } else if (input.contains("年")) {
            request.timeRange = "year";
        } else {
            request.timeRange = "month";
        }
        
        // 覆盖参数中的设置
        if (task.getParams() != null) {
            if (task.getParams().containsKey("analysis_type")) {
                request.analysisType = task.getParamAsString("analysis_type");
            }
            if (task.getParams().containsKey("data_source")) {
                request.dataSource = task.getParamAsString("data_source");
            }
            if (task.getParams().containsKey("time_range")) {
                request.timeRange = task.getParamAsString("time_range");
            }
        }
        
        return request;
    }

    private String generateReport(String request, String analysisData) {
        try {
            String prompt = String.format("""
                你是一个数据分析专家。请基于以下分析数据生成一份专业的分析报告。
                
                用户需求: %s
                
                分析数据:
                %s
                
                请生成包含以下内容的报告:
                1. 数据概览
                2. 关键发现
                3. 趋势分析
                4. 建议措施
                """, request, analysisData);
            
            return aiServiceClient.chat(prompt);
        } catch (Exception e) {
            log.warn("AI service call failed, using fallback", e);
            return "数据分析报告\n\n" + analysisData + "\n\n建议: 请关注数据变化趋势，及时调整策略。";
        }
    }

    private static class AnalysisRequest {
        String analysisType;
        String dataSource;
        String timeRange;
    }
}
