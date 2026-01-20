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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 翻译代理
 * 支持多语言翻译、语言检测、专业术语翻译
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TranslatorAgent extends AbstractAgent {

    private final AIServiceClient aiServiceClient;

    @Override
    public String getName() {
        return "Translator Agent";
    }

    @Override
    public AgentType getType() {
        return AgentType.CONVERSATION_AGENT; // 复用对话类型，也可以新增 TRANSLATOR_AGENT
    }

    @Override
    public String getDescription() {
        return "智能翻译代理，支持多语言互译、语言检测、专业术语翻译";
    }

    @Override
    public boolean canHandle(AgentTask task) {
        String input = task.getInput().toLowerCase();
        // 匹配翻译相关的关键词
        return input.contains("翻译") || input.contains("translate") ||
               input.contains("译成") || input.contains("转换成") ||
               input.matches(".*翻成(中文|英文|日文|韩文|法文|德文).*");
    }

    @Override
    public String[] getCapabilities() {
        return new String[]{
            "多语言翻译",
            "语言自动检测",
            "专业术语翻译",
            "保持格式翻译",
            "上下文理解翻译"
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
            
            // Step 1: 解析翻译请求
            updateStatus(AgentStatus.THINKING);
            TranslationRequest request = parseTranslationRequest(input);
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("解析翻译请求")
                .action("parse_request")
                .actionInput(input)
                .observation(String.format("源语言: %s, 目标语言: %s", 
                    request.sourceLanguage, request.targetLanguage))
                .timestamp(System.currentTimeMillis())
                .build());
            
            // Step 2: 检测源语言（如果未指定）
            if (request.sourceLanguage.equals("auto")) {
                updateStatus(AgentStatus.THINKING);
                request.sourceLanguage = detectLanguage(request.textToTranslate);
                
                result.addThoughtStep(AgentResult.ThoughtStep.builder()
                    .step(++step)
                    .thought("检测源文本语言")
                    .action("detect_language")
                    .actionInput(request.textToTranslate.substring(0, 
                        Math.min(50, request.textToTranslate.length())))
                    .observation("检测结果: " + request.sourceLanguage)
                    .timestamp(System.currentTimeMillis())
                    .build());
            }
            
            // Step 3: 执行翻译
            updateStatus(AgentStatus.RUNNING);
            String translatedText = translate(
                request.textToTranslate, 
                request.sourceLanguage, 
                request.targetLanguage
            );
            
            result.addThoughtStep(AgentResult.ThoughtStep.builder()
                .step(++step)
                .thought("执行翻译")
                .action("translate")
                .actionInput(String.format("%s -> %s", request.sourceLanguage, request.targetLanguage))
                .observation("翻译完成")
                .timestamp(System.currentTimeMillis())
                .build());
            
            // 构建输出
            StringBuilder output = new StringBuilder();
            output.append("📝 **翻译结果**\n\n");
            output.append(String.format("**源语言**: %s\n", getLanguageName(request.sourceLanguage)));
            output.append(String.format("**目标语言**: %s\n\n", getLanguageName(request.targetLanguage)));
            output.append("---\n\n");
            output.append(translatedText);
            
            result.setSuccess(true);
            result.setOutput(output.toString());
            result.setStatus(AgentStatus.COMPLETED);
            result.setIterations(step);
            
            // Token 使用统计
            result.setTokenUsage(AgentResult.TokenUsage.builder()
                .promptTokens(request.textToTranslate.length() / 4)
                .completionTokens(translatedText.length() / 4)
                .totalTokens((request.textToTranslate.length() + translatedText.length()) / 4)
                .build());
            
        } catch (Exception e) {
            log.error("Translation failed", e);
            result.setSuccess(false);
            result.setError("翻译失败: " + e.getMessage());
            result.setStatus(AgentStatus.ERROR);
        }
        
        return result;
    }

    /**
     * 解析翻译请求
     */
    private TranslationRequest parseTranslationRequest(String input) {
        TranslationRequest request = new TranslationRequest();
        request.sourceLanguage = "auto";
        request.targetLanguage = "zh"; // 默认翻译成中文
        
        // 解析目标语言
        if (input.contains("英文") || input.contains("英语") || input.contains("English")) {
            request.targetLanguage = "en";
        } else if (input.contains("日文") || input.contains("日语") || input.contains("Japanese")) {
            request.targetLanguage = "ja";
        } else if (input.contains("韩文") || input.contains("韩语") || input.contains("Korean")) {
            request.targetLanguage = "ko";
        } else if (input.contains("法文") || input.contains("法语") || input.contains("French")) {
            request.targetLanguage = "fr";
        } else if (input.contains("德文") || input.contains("德语") || input.contains("German")) {
            request.targetLanguage = "de";
        } else if (input.contains("中文") || input.contains("Chinese")) {
            request.targetLanguage = "zh";
        }
        
        // 提取要翻译的文本
        // 尝试匹配引号内的内容
        Pattern quotedPattern = Pattern.compile("[\"'\\u300c\\u300d\\u300e\\u300f\\u201c\\u201d](.+?)[\"'\\u300c\\u300d\\u300e\\u300f\\u201c\\u201d]");
        Matcher matcher = quotedPattern.matcher(input);
        if (matcher.find()) {
            request.textToTranslate = matcher.group(1);
        } else {
            // 移除翻译指令，剩下的就是要翻译的内容
            String text = input
                .replaceAll("请?帮我?把?", "")
                .replaceAll("翻译(成|为)?", "")
                .replaceAll("译成", "")
                .replaceAll("转换成", "")
                .replaceAll("(中文|英文|日文|韩文|法文|德文|英语|日语|韩语|法语|德语)", "")
                .replaceAll("^[：:，,\\s]+", "")
                .replaceAll("[：:，,\\s]+$", "")
                .trim();
            request.textToTranslate = text;
        }
        
        return request;
    }

    /**
     * 检测语言
     */
    private String detectLanguage(String text) {
        // 简单的语言检测逻辑
        if (text.matches(".*[\\u4e00-\\u9fa5]+.*")) {
            return "zh";
        } else if (text.matches(".*[\\u3040-\\u309F\\u30A0-\\u30FF]+.*")) {
            return "ja";
        } else if (text.matches(".*[\\uAC00-\\uD7AF]+.*")) {
            return "ko";
        } else {
            return "en";
        }
    }

    /**
     * 执行翻译
     */
    private String translate(String text, String sourceLang, String targetLang) {
        try {
            String prompt = String.format("""
                你是一个专业的翻译专家。请将以下%s文本翻译成%s。
                
                要求：
                1. 翻译要准确、自然、流畅
                2. 保持原文的语气和风格
                3. 专业术语要翻译准确
                4. 只输出翻译结果，不要添加解释
                
                原文：
                %s
                
                翻译：
                """, getLanguageName(sourceLang), getLanguageName(targetLang), text);
            
            return aiServiceClient.chat(prompt);
        } catch (Exception e) {
            log.warn("AI translation failed, using fallback", e);
            return "[翻译服务暂时不可用] " + text;
        }
    }

    /**
     * 获取语言显示名称
     */
    private String getLanguageName(String code) {
        return switch (code) {
            case "zh" -> "中文";
            case "en" -> "英文";
            case "ja" -> "日文";
            case "ko" -> "韩文";
            case "fr" -> "法文";
            case "de" -> "德文";
            case "auto" -> "自动检测";
            default -> code;
        };
    }

    /**
     * 翻译请求
     */
    private static class TranslationRequest {
        String textToTranslate;
        String sourceLanguage;
        String targetLanguage;
    }
}
