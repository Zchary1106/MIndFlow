package com.enterprise.knowledge.agent.tool;

import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 翻译工具
 * 使用 LLM 进行多语言翻译
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TranslationTool implements Tool {

    private final AIServiceClient aiServiceClient;

    // 支持的语言列表
    private static final List<String> SUPPORTED_LANGUAGES = List.of(
        "中文", "English", "日本語", "한국어", "Français", 
        "Deutsch", "Español", "Русский", "العربية", "Português"
    );

    @Override
    public String getName() {
        return "translation";
    }

    @Override
    public String getDescription() {
        return "多语言翻译工具，支持中文、英文、日语、韩语、法语、德语、西班牙语等主流语言互译";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return List.of(
            ToolParameter.builder()
                .name("text")
                .type("string")
                .description("需要翻译的文本内容")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("targetLanguage")
                .type("string")
                .description("目标语言，如：中文、English、日本語")
                .required(true)
                .enumValues(SUPPORTED_LANGUAGES)
                .build(),
            ToolParameter.builder()
                .name("sourceLanguage")
                .type("string")
                .description("源语言，不指定则自动检测")
                .required(false)
                .defaultValue("auto")
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String text = (String) params.get("text");
            String targetLanguage = (String) params.get("targetLanguage");
            String sourceLanguage = (String) params.getOrDefault("sourceLanguage", "auto");

            // 参数验证
            if (text == null || text.trim().isEmpty()) {
                return ToolResult.failure("翻译文本不能为空");
            }
            if (targetLanguage == null || targetLanguage.trim().isEmpty()) {
                return ToolResult.failure("目标语言不能为空");
            }
            if (text.length() > 5000) {
                return ToolResult.failure("文本过长，最多支持 5000 字符");
            }

            log.info("Translating text to {}, source: {}, length: {}", 
                    targetLanguage, sourceLanguage, text.length());

            // 构建翻译 prompt
            String prompt = buildTranslationPrompt(text, targetLanguage, sourceLanguage);

            // 调用 LLM 进行翻译
            String translatedText = aiServiceClient.generateAnswer(prompt, "", "gpt-4", 2000).getAnswer();

            // 检测源语言 (简单实现)
            String detectedLanguage = "auto".equals(sourceLanguage) 
                    ? detectLanguage(text) 
                    : sourceLanguage;

            return ToolResult.builder()
                    .success(true)
                    .data(Map.of(
                        "originalText", text,
                        "translatedText", translatedText,
                        "sourceLanguage", detectedLanguage,
                        "targetLanguage", targetLanguage
                    ))
                    .message(translatedText)
                    .build();

        } catch (Exception e) {
            log.error("Translation failed: {}", e.getMessage());
            return ToolResult.failure("翻译失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "将 'Hello, how are you?' 翻译成中文";
    }

    /**
     * 构建翻译 prompt
     */
    private String buildTranslationPrompt(String text, String targetLanguage, String sourceLanguage) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("你是一个专业的翻译专家。请将以下文本翻译成").append(targetLanguage).append("。\n\n");
        
        if (!"auto".equals(sourceLanguage)) {
            prompt.append("源语言: ").append(sourceLanguage).append("\n");
        }
        
        prompt.append("翻译要求:\n");
        prompt.append("1. 保持原文的语气和风格\n");
        prompt.append("2. 专业术语准确翻译\n");
        prompt.append("3. 语句通顺自然\n");
        prompt.append("4. 只输出翻译结果，不要添加任何解释\n\n");
        prompt.append("原文:\n").append(text);
        
        return prompt.toString();
    }

    /**
     * 简单的语言检测
     */
    private String detectLanguage(String text) {
        // 简单的语言检测逻辑
        if (text.matches(".*[\\u4e00-\\u9fa5]+.*")) {
            return "中文";
        } else if (text.matches(".*[\\u3040-\\u309F\\u30A0-\\u30FF]+.*")) {
            return "日本語";
        } else if (text.matches(".*[\\uAC00-\\uD7AF]+.*")) {
            return "한국어";
        } else if (text.matches(".*[\\u0400-\\u04FF]+.*")) {
            return "Русский";
        } else if (text.matches(".*[\\u0600-\\u06FF]+.*")) {
            return "العربية";
        } else {
            return "English";
        }
    }
}
