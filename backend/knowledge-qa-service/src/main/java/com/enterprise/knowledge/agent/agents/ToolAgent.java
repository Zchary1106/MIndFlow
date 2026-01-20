package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.agent.tool.*;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通用工具代理
 * 可以根据用户输入自动选择并执行适当的工具
 * 支持：网页抓取、数据分析、SQL查询等
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ToolAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final KnowledgeSearchTool knowledgeSearchTool;
    private final DocumentSummaryTool documentSummaryTool;
    private final DataAnalysisTool dataAnalysisTool;
    private final SqlQueryTool sqlQueryTool;
    private final WebScrapeTool webScrapeTool;

    // URL 正则匹配
    private static final Pattern URL_PATTERN = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)", 
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public String getName() {
        return "Tool Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.WORKFLOW;  // 使用 WORKFLOW 类型
    }

    @Override
    public String getDescription() {
        return "通用工具代理，支持网页抓取、数据分析、SQL查询等多种工具";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        String input = task.getInput().toLowerCase();
        // 检测是否需要使用工具
        return containsUrl(task.getInput()) ||
               input.contains("抓取") || input.contains("爬取") || input.contains("获取网页") ||
               input.contains("分析数据") || input.contains("统计") ||
               input.contains("查询数据库") || input.contains("sql") ||
               task.getTargetAgentType() == AgentType.WORKFLOW;
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "网页内容抓取",
            "网页链接提取",
            "数据分析统计",
            "SQL 数据查询",
            "文档摘要生成",
            "知识库搜索"
        };
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        AgentResult result = AgentResult.builder()
            .taskId(task.getTaskId())
            .build();

        int step = 0;
        String input = task.getInput();
        List<String> toolOutputs = new ArrayList<>();

        try {
            // Step 1: 分析用户意图
            updateStatus(AgentStatus.THINKING);
            String intentAnalysis = analyzeIntent(input);
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("分析用户意图")
                .action("analyze_intent")
                .actionInput(input)
                .observation(intentAnalysis)
                .timestamp(System.currentTimeMillis())
                .build());

            // Step 2: 检测并执行网页抓取
            if (shouldScrapeWeb(input)) {
                String url = extractUrl(input);
                if (url != null) {
                    updateStatus(AgentStatus.RUNNING);
                    Tool.ToolResult scrapeResult = executeWebScrape(url, input);
                    
                    result.addThoughtStep(AgentResult.ThoughtStep.builder()
                        .step(++step)
                        .thought("检测到 URL，执行网页抓取")
                        .action("web_scrape")
                        .actionInput(url)
                        .observation(scrapeResult.isSuccess() ? "抓取成功" : "抓取失败: " + scrapeResult.getError())
                        .timestamp(System.currentTimeMillis())
                        .build());

                    result.addToolUsage(AgentResult.ToolUsage.builder()
                        .toolName("web_scrape")
                        .input(url)
                        .output(scrapeResult.getOutput())
                        .success(scrapeResult.isSuccess())
                        .duration(scrapeResult.getDuration())
                        .build());

                    if (scrapeResult.isSuccess()) {
                        toolOutputs.add("【网页抓取结果】\n" + scrapeResult.getOutput());
                    }
                }
            }

            // Step 3: 检测并执行数据分析
            if (shouldAnalyzeData(input)) {
                updateStatus(AgentStatus.RUNNING);
                Map<String, Object> analysisParams = new HashMap<>();
                analysisParams.put("query", input);
                analysisParams.put("data_source", task.getParams().getOrDefault("data_source", "sample"));
                
                Tool.ToolResult analysisResult = dataAnalysisTool.execute(analysisParams);
                
                result.addThoughtStep(AgentResult.ThoughtStep.builder()
                    .step(++step)
                    .thought("执行数据分析")
                    .action("data_analysis")
                    .actionInput(input)
                    .observation(analysisResult.isSuccess() ? "分析完成" : "分析失败")
                    .timestamp(System.currentTimeMillis())
                    .build());

                result.addToolUsage(AgentResult.ToolUsage.builder()
                    .toolName("data_analysis")
                    .input(input)
                    .output(analysisResult.getOutput())
                    .success(analysisResult.isSuccess())
                    .duration(analysisResult.getDuration())
                    .build());

                if (analysisResult.isSuccess()) {
                    toolOutputs.add("【数据分析结果】\n" + analysisResult.getOutput());
                }
            }

            // Step 4: 检测并执行 SQL 查询
            if (shouldQuerySql(input)) {
                String sql = extractSql(input);
                if (sql != null) {
                    updateStatus(AgentStatus.RUNNING);
                    Map<String, Object> sqlParams = new HashMap<>();
                    sqlParams.put("sql", sql);
                    
                    Tool.ToolResult sqlResult = sqlQueryTool.execute(sqlParams);
                    
                    result.addThoughtStep(AgentResult.ThoughtStep.builder()
                        .step(++step)
                        .thought("执行 SQL 查询")
                        .action("sql_query")
                        .actionInput(sql)
                        .observation(sqlResult.isSuccess() ? "查询成功" : "查询失败")
                        .timestamp(System.currentTimeMillis())
                        .build());

                    result.addToolUsage(AgentResult.ToolUsage.builder()
                        .toolName("sql_query")
                        .input(sql)
                        .output(sqlResult.getOutput())
                        .success(sqlResult.isSuccess())
                        .duration(sqlResult.getDuration())
                        .build());

                    if (sqlResult.isSuccess()) {
                        toolOutputs.add("【SQL 查询结果】\n" + sqlResult.getOutput());
                    }
                }
            }

            // Step 5: 使用 AI 总结结果
            updateStatus(AgentStatus.THINKING);
            String finalAnswer;
            if (!toolOutputs.isEmpty()) {
                String context = String.join("\n\n", toolOutputs);
                finalAnswer = summarizeWithAI(input, context);
            } else {
                finalAnswer = "抱歉，我没有找到可以执行的操作。请提供更明确的指令，例如：\n" +
                    "- 抓取网页内容：请帮我抓取 https://example.com 的内容\n" +
                    "- 数据分析：请分析最近的销售数据\n" +
                    "- SQL 查询：请查询用户表中的数据";
            }

            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("生成最终回答")
                .action("generate_answer")
                .actionInput("综合工具执行结果")
                .observation("回答生成完成")
                .timestamp(System.currentTimeMillis())
                .build());

            // 设置结果
            result.setSuccess(true);
            result.setOutput(finalAnswer);
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);

            result.setTokenUsage(AgentResult.TokenUsage.builder()
                .promptTokens(300)
                .completionTokens(150)
                .totalTokens(450)
                .build());

        } catch (Exception e) {
            log.error("Tool Agent execution failed", e);
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }

        return result;
    }

    /**
     * 分析用户意图
     */
    private String analyzeIntent(String input) {
        List<String> intents = new ArrayList<>();
        if (containsUrl(input)) intents.add("网页抓取");
        if (shouldAnalyzeData(input)) intents.add("数据分析");
        if (shouldQuerySql(input)) intents.add("SQL查询");
        return intents.isEmpty() ? "通用查询" : String.join(", ", intents);
    }

    /**
     * 检查是否包含 URL
     */
    private boolean containsUrl(String input) {
        return URL_PATTERN.matcher(input).find();
    }

    /**
     * 提取 URL
     */
    private String extractUrl(String input) {
        Matcher matcher = URL_PATTERN.matcher(input);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 是否应该抓取网页
     */
    private boolean shouldScrapeWeb(String input) {
        String lower = input.toLowerCase();
        return containsUrl(input) || 
               lower.contains("抓取") || 
               lower.contains("爬取") || 
               lower.contains("获取网页") ||
               lower.contains("访问") ||
               lower.contains("打开网址");
    }

    /**
     * 执行网页抓取
     */
    private Tool.ToolResult executeWebScrape(String url, String input) {
        Map<String, Object> params = new HashMap<>();
        params.put("url", url);
        
        // 根据用户输入判断提取类型
        String lower = input.toLowerCase();
        if (lower.contains("链接") || lower.contains("link")) {
            params.put("extract_type", "links");
        } else if (lower.contains("图片") || lower.contains("image")) {
            params.put("extract_type", "images");
        } else if (lower.contains("html") || lower.contains("源码")) {
            params.put("extract_type", "html");
        } else {
            params.put("extract_type", "text");
        }
        
        params.put("max_length", 5000);
        
        return webScrapeTool.execute(params);
    }

    /**
     * 是否应该分析数据
     */
    private boolean shouldAnalyzeData(String input) {
        String lower = input.toLowerCase();
        return lower.contains("分析") || 
               lower.contains("统计") || 
               lower.contains("趋势") ||
               lower.contains("报表");
    }

    /**
     * 是否应该查询 SQL
     */
    private boolean shouldQuerySql(String input) {
        String lower = input.toLowerCase();
        return lower.contains("sql") || 
               lower.contains("查询数据库") || 
               lower.contains("select") ||
               lower.contains("数据库查询");
    }

    /**
     * 提取 SQL 语句
     */
    private String extractSql(String input) {
        // 尝试匹配 SQL 语句
        Pattern sqlPattern = Pattern.compile(
            "(SELECT\\s+.+?(?:;|$))", 
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        );
        Matcher matcher = sqlPattern.matcher(input);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * 使用 AI 总结结果
     */
    private String summarizeWithAI(String question, String context) {
        try {
            String prompt = String.format("""
                用户请求: %s
                
                工具执行结果:
                %s
                
                请根据上述工具执行结果，为用户提供清晰、有条理的回答。
                """, question, context);
            
            return aiServiceClient.chat(prompt);
        } catch (Exception e) {
            log.warn("AI summarization failed, returning raw results", e);
            return "以下是工具执行结果：\n\n" + context;
        }
    }
}
