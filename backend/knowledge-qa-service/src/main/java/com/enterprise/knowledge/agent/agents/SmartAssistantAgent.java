package com.enterprise.knowledge.agent.agents;

import com.enterprise.knowledge.agent.core.AbstractAgent;
import com.enterprise.knowledge.agent.core.AgentStatus;
import com.enterprise.knowledge.agent.core.AgentType;
import com.enterprise.knowledge.agent.model.AgentContext;
import com.enterprise.knowledge.agent.model.AgentResult;
import com.enterprise.knowledge.agent.model.AgentTask;
import com.enterprise.knowledge.agent.tool.*;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 智能助手 Agent
 * 
 * 一个多功能的 AI 助手，能够:
 * - 理解用户意图
 * - 自动选择合适的工具
 * - 执行多步骤任务
 * - 整合结果返回用户
 * 
 * 使用 ReAct (Reasoning + Acting) 模式
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class SmartAssistantAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;
    private final Map<String, Tool> toolRegistry;
    
    private AgentStatus status = AgentStatus.IDLE;
    private AgentContext context;

    // 最大思考步骤，防止无限循环
    private static final int MAX_STEPS = 10;

    public SmartAssistantAgent(
            AIServiceClient aiServiceClient,
            KnowledgeSearchTool knowledgeSearchTool,
            DocumentSummaryTool documentSummaryTool,
            WeatherTool weatherTool,
            TranslationTool translationTool,
            CalculatorTool calculatorTool
    ) {
        this.aiServiceClient = aiServiceClient;
        
        // 注册所有可用工具
        this.toolRegistry = new HashMap<>();
        registerTool(knowledgeSearchTool);
        registerTool(documentSummaryTool);
        registerTool(weatherTool);
        registerTool(translationTool);
        registerTool(calculatorTool);
        
        log.info("SmartAssistantAgent initialized with {} tools", toolRegistry.size());
    }

    private void registerTool(Tool tool) {
        toolRegistry.put(tool.getName(), tool);
    }

    @Override
    public String getId() {
        return "smart-assistant-001";
    }

    @Override
    public String getName() {
        return "智能助手";
    }

    @Override
    public AgentType getType() {
        return AgentType.ASSISTANT;
    }

    @Override
    public String getDescription() {
        return "一个多功能的 AI 助手，可以搜索知识库、查询天气、翻译文本、数学计算等";
    }

    @Override
    public void initialize(AgentContext context) {
        this.context = context;
        this.status = AgentStatus.READY;
        log.info("SmartAssistantAgent initialized with context");
    }

    @Override
    protected AgentResult doExecute(AgentTask task) {
        return executeInternal(task);
    }

    @Override
    public AgentResult execute(AgentTask task) {
        this.status = AgentStatus.RUNNING;
        log.info("Executing task: {}", task.getInput());
        return executeInternal(task);
    }

    private AgentResult executeInternal(AgentTask task) {

        try {
            String userInput = task.getInput();
            List<ThinkStep> thinkingProcess = new ArrayList<>();
            
            // ReAct 循环：思考 -> 行动 -> 观察 -> 重复
            String finalAnswer = null;
            int step = 0;
            
            while (step < MAX_STEPS && finalAnswer == null) {
                step++;
                log.info("=== Step {} ===", step);
                
                // 1. 思考：分析用户意图，决定下一步行动
                ThinkResult thinkResult = think(userInput, thinkingProcess);
                
                thinkingProcess.add(new ThinkStep(
                    step,
                    "思考",
                    thinkResult.thought
                ));
                
                // 2. 检查是否可以直接回答
                if (thinkResult.canAnswer) {
                    finalAnswer = thinkResult.answer;
                    break;
                }
                
                // 3. 行动：执行工具
                if (thinkResult.toolName != null) {
                    Tool tool = toolRegistry.get(thinkResult.toolName);
                    if (tool != null) {
                        log.info("Using tool: {} with params: {}", thinkResult.toolName, thinkResult.toolParams);
                        
                        Tool.ToolResult toolResult = tool.execute(thinkResult.toolParams);
                        
                        thinkingProcess.add(new ThinkStep(
                            step,
                            "行动",
                            String.format("调用工具 [%s]: %s", thinkResult.toolName, thinkResult.toolParams)
                        ));
                        
                        // 4. 观察：记录工具返回结果
                        String observation = toolResult.isSuccess() 
                            ? toolResult.getMessage() 
                            : "工具执行失败: " + toolResult.getMessage();
                        
                        thinkingProcess.add(new ThinkStep(
                            step,
                            "观察",
                            observation
                        ));
                    } else {
                        thinkingProcess.add(new ThinkStep(
                            step,
                            "错误",
                            "未找到工具: " + thinkResult.toolName
                        ));
                    }
                }
            }

            // 如果循环结束还没有答案，生成最终答案
            if (finalAnswer == null) {
                finalAnswer = generateFinalAnswer(userInput, thinkingProcess);
            }

            this.status = AgentStatus.IDLE;
            
            return AgentResult.builder()
                    .success(true)
                    .output(finalAnswer)
                    .data(Map.of(
                        "steps", step,
                        "thinkingProcess", thinkingProcess
                    ))
                    .build();

        } catch (Exception e) {
            log.error("Agent execution failed: {}", e.getMessage(), e);
            this.status = AgentStatus.ERROR;
            
            return AgentResult.builder()
                    .success(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * 思考：分析当前状态，决定下一步行动
     */
    private ThinkResult think(String userInput, List<ThinkStep> history) {
        // 构建思考 prompt
        String prompt = buildThinkPrompt(userInput, history);
        
        try {
            // 调用 LLM 进行思考
            String response = aiServiceClient.generateAnswer(prompt, "", "gpt-4").getAnswer();
            
            // 解析 LLM 响应
            return parseThinkResponse(response);
        } catch (Exception e) {
            log.error("Think failed: {}", e.getMessage());
            // 降级：使用规则匹配
            return ruleBasedThink(userInput);
        }
    }

    /**
     * 构建思考 prompt
     */
    private String buildThinkPrompt(String userInput, List<ThinkStep> history) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("你是一个智能助手，需要帮助用户解决问题。\n\n");
        prompt.append("可用工具:\n");
        for (Tool tool : toolRegistry.values()) {
            prompt.append(String.format("- %s: %s\n", tool.getName(), tool.getDescription()));
        }
        
        prompt.append("\n用户问题: ").append(userInput).append("\n\n");
        
        if (!history.isEmpty()) {
            prompt.append("之前的思考过程:\n");
            for (ThinkStep step : history) {
                prompt.append(String.format("[%s] %s\n", step.type, step.content));
            }
            prompt.append("\n");
        }
        
        prompt.append("请分析并决定下一步:\n");
        prompt.append("1. 如果可以直接回答，输出: ANSWER: [你的回答]\n");
        prompt.append("2. 如果需要使用工具，输出: TOOL: [工具名] PARAMS: {参数JSON}\n");
        prompt.append("3. 先输出你的思考过程: THOUGHT: [你的思考]\n");
        
        return prompt.toString();
    }

    /**
     * 解析 LLM 思考响应
     */
    private ThinkResult parseThinkResponse(String response) {
        ThinkResult result = new ThinkResult();
        
        // 提取思考内容
        Pattern thoughtPattern = Pattern.compile("THOUGHT:\\s*(.+?)(?=TOOL:|ANSWER:|$)", Pattern.DOTALL);
        Matcher thoughtMatcher = thoughtPattern.matcher(response);
        if (thoughtMatcher.find()) {
            result.thought = thoughtMatcher.group(1).trim();
        }
        
        // 检查是否直接回答
        Pattern answerPattern = Pattern.compile("ANSWER:\\s*(.+)", Pattern.DOTALL);
        Matcher answerMatcher = answerPattern.matcher(response);
        if (answerMatcher.find()) {
            result.canAnswer = true;
            result.answer = answerMatcher.group(1).trim();
            return result;
        }
        
        // 检查是否需要使用工具
        Pattern toolPattern = Pattern.compile("TOOL:\\s*(\\w+)\\s*PARAMS:\\s*(\\{.+?\\})", Pattern.DOTALL);
        Matcher toolMatcher = toolPattern.matcher(response);
        if (toolMatcher.find()) {
            result.toolName = toolMatcher.group(1).trim();
            String paramsJson = toolMatcher.group(2).trim();
            result.toolParams = parseParams(paramsJson);
        }
        
        return result;
    }

    /**
     * 基于规则的意图识别 (降级方案)
     */
    private ThinkResult ruleBasedThink(String userInput) {
        ThinkResult result = new ThinkResult();
        String input = userInput.toLowerCase();
        
        // 天气相关
        if (input.contains("天气") || input.contains("weather")) {
            result.thought = "用户询问天气信息，需要使用天气工具";
            result.toolName = "weather_query";
            String city = extractCity(userInput);
            result.toolParams = Map.of("city", city);
            return result;
        }
        
        // 翻译相关
        if (input.contains("翻译") || input.contains("translate")) {
            result.thought = "用户需要翻译，使用翻译工具";
            result.toolName = "translation";
            result.toolParams = Map.of(
                "text", extractTextToTranslate(userInput),
                "targetLanguage", extractTargetLanguage(userInput)
            );
            return result;
        }
        
        // 计算相关
        if (input.contains("计算") || input.contains("算") || input.matches(".*[0-9+\\-*/^()]+.*")) {
            result.thought = "用户需要数学计算，使用计算器工具";
            result.toolName = "calculator";
            result.toolParams = Map.of("expression", extractExpression(userInput));
            return result;
        }
        
        // 知识搜索
        if (input.contains("搜索") || input.contains("查找") || input.contains("什么是")) {
            result.thought = "用户需要搜索知识库";
            result.toolName = "knowledge_search";
            result.toolParams = Map.of("query", userInput, "topK", 5);
            return result;
        }
        
        // 默认：直接回答
        result.thought = "这是一个简单问题，可以直接回答";
        result.canAnswer = true;
        result.answer = "我理解您的问题是: " + userInput + "。请问您需要我帮您做什么具体的事情呢？";
        
        return result;
    }

    /**
     * 生成最终答案
     */
    private String generateFinalAnswer(String userInput, List<ThinkStep> thinkingProcess) {
        StringBuilder context = new StringBuilder();
        for (ThinkStep step : thinkingProcess) {
            if ("观察".equals(step.type)) {
                context.append(step.content).append("\n");
            }
        }
        
        String prompt = String.format(
            "基于以下信息，回答用户的问题。\n\n" +
            "用户问题: %s\n\n" +
            "收集到的信息:\n%s\n\n" +
            "请给出简洁、有帮助的回答:",
            userInput,
            context.toString()
        );
        
        try {
            return aiServiceClient.generateAnswer(prompt, "", "gpt-4").getAnswer();
        } catch (Exception e) {
            return "抱歉，我在处理您的请求时遇到了问题。已收集到的信息: " + context.toString();
        }
    }

    // ========== 辅助方法 ==========

    private Map<String, Object> parseParams(String json) {
        // 简单的 JSON 解析
        Map<String, Object> params = new HashMap<>();
        json = json.replaceAll("[{}]", "").trim();
        String[] pairs = json.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split(":");
            if (kv.length == 2) {
                String key = kv[0].trim().replaceAll("\"", "");
                String value = kv[1].trim().replaceAll("\"", "");
                params.put(key, value);
            }
        }
        return params;
    }

    private String extractCity(String input) {
        // 简单提取城市名
        String[] cities = {"北京", "上海", "广州", "深圳", "杭州", "成都", "New York", "London", "Tokyo"};
        for (String city : cities) {
            if (input.contains(city)) return city;
        }
        return "北京";
    }

    private String extractTextToTranslate(String input) {
        // 提取要翻译的文本
        return input.replaceAll("(?i)(翻译|translate|成|为|到).*?(中文|英文|日文|English|Chinese)", "").trim();
    }

    private String extractTargetLanguage(String input) {
        if (input.contains("中文") || input.contains("Chinese")) return "中文";
        if (input.contains("英文") || input.contains("English")) return "English";
        if (input.contains("日文") || input.contains("Japanese")) return "日本語";
        return "中文";
    }

    private String extractExpression(String input) {
        // 提取数学表达式
        return input.replaceAll("[^0-9+\\-*/^().\\s]", "").trim();
    }

    @Override
    public boolean canHandle(AgentTask task) {
        // 智能助手可以处理大多数任务
        return true;
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "knowledge_search",   // 知识搜索
            "weather_query",      // 天气查询
            "translation",        // 翻译
            "calculation",        // 计算
            "document_summary",   // 文档摘要
            "general_qa"          // 通用问答
        };
    }

    @Override
    public AgentStatus getStatus() {
        return status;
    }

    @Override
    public void stop() {
        this.status = AgentStatus.STOPPED;
        log.info("SmartAssistantAgent stopped");
    }

    // ========== 内部类 ==========

    private static class ThinkResult {
        String thought;
        boolean canAnswer = false;
        String answer;
        String toolName;
        Map<String, Object> toolParams;
    }

    private static class ThinkStep {
        int stepNum;
        String type;
        String content;

        ThinkStep(int stepNum, String type, String content) {
            this.stepNum = stepNum;
            this.type = type;
            this.content = content;
        }
    }
}
