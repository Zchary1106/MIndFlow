package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Document Summary Job
 * Uses AI to generate summaries for documents in the knowledge base
 * 
 * Config example:
 * {
 *   "batchSize": 10,
 *   "maxLength": 500,
 *   "targetStatus": "PENDING_SUMMARY",
 *   "model": "claude"
 * }
 */
@Slf4j
@Component
public class DocumentSummaryJob extends BaseJob {

    @Value("${ai-service.llm-url:http://llm-service:8000}")
    private String llmServiceUrl;

    @Resource
    private JdbcTemplate jdbcTemplate;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        JsonNode configNode = config != null && !config.isEmpty() 
            ? objectMapper.readTree(config) 
            : objectMapper.createObjectNode();

        int batchSize = configNode.has("batchSize") ? configNode.get("batchSize").asInt() : 10;
        int maxLength = configNode.has("maxLength") ? configNode.get("maxLength").asInt() : 500;
        String model = configNode.has("model") ? configNode.get("model").asText() : "claude";

        log.info("Starting document summary job. Batch size: {}, Max length: {}", batchSize, maxLength);

        // Query documents without summary
        String sql = """
            SELECT id, title, content, file_type 
            FROM documents 
            WHERE (summary IS NULL OR summary = '') 
            AND status = 'ACTIVE' 
            AND deleted = 0 
            ORDER BY create_time ASC 
            LIMIT ?
            """;

        List<Map<String, Object>> documents = jdbcTemplate.queryForList(sql, batchSize);

        if (documents.isEmpty()) {
            return "No documents pending summary generation";
        }

        int successCount = 0;
        int failCount = 0;
        StringBuilder details = new StringBuilder();

        for (Map<String, Object> doc : documents) {
            Long docId = ((Number) doc.get("id")).longValue();
            String title = (String) doc.get("title");
            String content = (String) doc.get("content");

            try {
                if (content == null || content.length() < 50) {
                    log.warn("Document {} has insufficient content for summary", docId);
                    continue;
                }

                // Truncate content if too long
                String truncatedContent = content.length() > 8000 
                    ? content.substring(0, 8000) + "..." 
                    : content;

                // Generate summary using AI
                String summary = generateSummary(title, truncatedContent, maxLength, model);

                // Update document with summary
                String updateSql = "UPDATE documents SET summary = ?, summary_generated_at = ? WHERE id = ?";
                jdbcTemplate.update(updateSql, summary, LocalDateTime.now(), docId);

                successCount++;
                details.append(String.format("✓ Doc #%d: %s\n", docId, title));
                log.info("Generated summary for document: {} (ID: {})", title, docId);

            } catch (Exception e) {
                failCount++;
                details.append(String.format("✗ Doc #%d: %s - Error: %s\n", docId, title, e.getMessage()));
                log.error("Failed to generate summary for document {}: {}", docId, e.getMessage());
            }
        }

        String result = String.format(
            "Document Summary Generation Complete\n" +
            "=====================================\n" +
            "Total processed: %d\n" +
            "Success: %d\n" +
            "Failed: %d\n" +
            "Time: %s\n\n" +
            "Details:\n%s",
            documents.size(), successCount, failCount,
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
            details.toString()
        );

        return result;
    }

    private String generateSummary(String title, String content, int maxLength, String model) {
        String prompt = String.format(
            "请为以下文档生成一个简洁的中文摘要，不超过%d字。只返回摘要内容，不要添加任何前缀或解释。\n\n" +
            "文档标题：%s\n\n" +
            "文档内容：\n%s",
            maxLength, title, content
        );

        Map<String, Object> request = new HashMap<>();
        request.put("question", prompt);
        request.put("context", "");
        request.put("model", model);
        request.put("max_tokens", maxLength * 2);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        try {
            LLMResponse response = restTemplate.postForObject(
                llmServiceUrl + "/api/generate",
                entity,
                LLMResponse.class
            );

            if (response != null && response.getAnswer() != null) {
                return response.getAnswer().trim();
            }
        } catch (Exception e) {
            log.error("LLM service call failed: {}", e.getMessage());
            throw new RuntimeException("Failed to generate summary: " + e.getMessage());
        }

        throw new RuntimeException("Empty response from LLM service");
    }

    @Data
    public static class LLMResponse {
        private String answer;
        
        @JsonProperty("model_used")
        private String modelUsed;
        
        @JsonProperty("tokens_used")
        private Integer tokensUsed;
    }
}
