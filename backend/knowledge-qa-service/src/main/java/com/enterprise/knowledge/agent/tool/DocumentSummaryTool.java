package com.enterprise.knowledge.agent.tool;

import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 文档摘要工具
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentSummaryTool implements Tool {

    private final DocumentMapper documentMapper;
    private final AIServiceClient aiServiceClient;

    @Override
    public String getName() {
        return "document_summary";
    }

    @Override
    public String getDescription() {
        return "生成文档的摘要。当需要总结长文档、提取关键信息或生成文档概述时使用此工具。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            ToolParameter.builder()
                .name("document_id")
                .type("number")
                .description("文档ID")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("max_length")
                .type("number")
                .description("摘要最大长度")
                .required(false)
                .defaultValue(500)
                .build(),
            ToolParameter.builder()
                .name("style")
                .type("string")
                .description("摘要风格")
                .required(false)
                .enumValues(Arrays.asList("brief", "detailed", "bullet_points"))
                .defaultValue("brief")
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            Long documentId = ((Number) params.get("document_id")).longValue();
            int maxLength = params.containsKey("max_length") ? 
                ((Number) params.get("max_length")).intValue() : 500;
            String style = (String) params.getOrDefault("style", "brief");
            
            log.info("Generate summary: documentId={}, maxLength={}, style={}", 
                documentId, maxLength, style);
            
            // Get document from database
            Document document = documentMapper.selectById(documentId);
            if (document == null) {
                return ToolResult.failure("文档不存在: ID=" + documentId);
            }
            
            // Get document content (use description or title as fallback)
            String content = document.getDescription();
            if (content == null || content.isEmpty()) {
                content = "文档标题: " + document.getTitle() + "\n文件类型: " + document.getFileType();
            }
            
            // Generate summary based on style
            String prompt;
            switch (style) {
                case "bullet_points":
                    prompt = String.format("请用要点形式总结以下内容，最多%d字:\n%s", maxLength, content);
                    break;
                case "detailed":
                    prompt = String.format("请详细总结以下内容，最多%d字:\n%s", maxLength, content);
                    break;
                default:
                    prompt = String.format("请简洁总结以下内容，最多%d字:\n%s", maxLength, content);
            }
            
            // Call AI service for summary
            String summary;
            try {
                summary = aiServiceClient.summarize(content, maxLength);
            } catch (Exception e) {
                log.warn("AI summarize failed, using fallback: {}", e.getMessage());
                summary = String.format("文档 [%s] 摘要:\n%s", 
                    document.getTitle(),
                    content.length() > maxLength ? content.substring(0, maxLength) + "..." : content);
            }
            
            return ToolResult.success(String.format("文档 #%d 摘要 (%s 风格):\n%s", documentId, style, summary));
        } catch (Exception e) {
            log.error("Document summary failed", e);
            return ToolResult.failure("摘要生成失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "document_summary({\"document_id\": 123, \"style\": \"bullet_points\"})";
    }
}
