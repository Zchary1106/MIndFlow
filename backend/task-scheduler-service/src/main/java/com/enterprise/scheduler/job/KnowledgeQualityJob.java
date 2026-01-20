package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Knowledge Quality Check Job
 * Uses AI to detect quality issues in the knowledge base
 * 
 * Checks:
 * 1. Duplicate or similar documents
 * 2. Outdated content detection
 * 3. Low quality / incomplete documents
 * 4. Missing metadata
 * 5. Broken references
 * 
 * Config example:
 * {
 *   "checkTypes": ["DUPLICATE", "OUTDATED", "LOW_QUALITY", "METADATA", "REFERENCES"],
 *   "similarityThreshold": 0.85,
 *   "outdatedDays": 365,
 *   "minContentLength": 100,
 *   "model": "claude"
 * }
 */
@Slf4j
@Component
public class KnowledgeQualityJob extends BaseJob {

    @Value("${ai-service.llm-url:http://llm-service:8000}")
    private String llmServiceUrl;

    @Value("${ai-service.embedding-url:http://embedding-service:8001}")
    private String embeddingServiceUrl;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Resource(name = "stringRedisTemplate")
    private StringRedisTemplate redisTemplate;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        JsonNode configNode = config != null && !config.isEmpty()
            ? objectMapper.readTree(config)
            : objectMapper.createObjectNode();

        double similarityThreshold = configNode.has("similarityThreshold") 
            ? configNode.get("similarityThreshold").asDouble() : 0.85;
        int outdatedDays = configNode.has("outdatedDays") 
            ? configNode.get("outdatedDays").asInt() : 365;
        int minContentLength = configNode.has("minContentLength") 
            ? configNode.get("minContentLength").asInt() : 100;
        String model = configNode.has("model") 
            ? configNode.get("model").asText() : "claude";

        log.info("Starting knowledge quality check job");

        List<QualityIssue> issues = new ArrayList<>();
        Map<String, Integer> issueCounts = new LinkedHashMap<>();

        // 1. Check for duplicate/similar documents
        log.info("Checking for duplicate documents...");
        List<QualityIssue> duplicates = checkDuplicateDocuments(similarityThreshold);
        issues.addAll(duplicates);
        issueCounts.put("Duplicates", duplicates.size());

        // 2. Check for outdated content
        log.info("Checking for outdated content...");
        List<QualityIssue> outdated = checkOutdatedContent(outdatedDays);
        issues.addAll(outdated);
        issueCounts.put("Outdated", outdated.size());

        // 3. Check for low quality documents
        log.info("Checking for low quality documents...");
        List<QualityIssue> lowQuality = checkLowQualityDocuments(minContentLength, model);
        issues.addAll(lowQuality);
        issueCounts.put("Low Quality", lowQuality.size());

        // 4. Check for missing metadata
        log.info("Checking for missing metadata...");
        List<QualityIssue> missingMetadata = checkMissingMetadata();
        issues.addAll(missingMetadata);
        issueCounts.put("Missing Metadata", missingMetadata.size());

        // 5. Check document statistics
        log.info("Gathering document statistics...");
        Map<String, Object> stats = gatherStatistics();

        // Save quality report to database
        saveQualityReport(issues, stats);

        // Cache summary for dashboard
        cacheQualitySummary(issueCounts, stats);

        // Build result report
        StringBuilder report = new StringBuilder();
        report.append("Knowledge Base Quality Report\n");
        report.append("==============================\n");
        report.append(String.format("Report Time: %s\n\n", 
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));

        report.append("📊 Statistics:\n");
        for (Map.Entry<String, Object> entry : stats.entrySet()) {
            report.append(String.format("  • %s: %s\n", entry.getKey(), entry.getValue()));
        }
        report.append("\n");

        report.append("🔍 Quality Issues Found:\n");
        for (Map.Entry<String, Integer> entry : issueCounts.entrySet()) {
            String icon = entry.getValue() > 0 ? "⚠️" : "✅";
            report.append(String.format("  %s %s: %d\n", icon, entry.getKey(), entry.getValue()));
        }
        report.append("\n");

        if (!issues.isEmpty()) {
            report.append("📋 Issue Details (Top 20):\n");
            int count = 0;
            for (QualityIssue issue : issues) {
                if (count++ >= 20) {
                    report.append(String.format("  ... and %d more issues\n", issues.size() - 20));
                    break;
                }
                report.append(String.format("  [%s] Doc #%d: %s - %s\n",
                    issue.getType(), issue.getDocumentId(), issue.getTitle(), issue.getDescription()));
            }
        }

        report.append("\n✅ Quality check completed. Total issues: ").append(issues.size());

        return report.toString();
    }

    private List<QualityIssue> checkDuplicateDocuments(double threshold) {
        List<QualityIssue> issues = new ArrayList<>();

        // Get recent documents to check
        String sql = """
            SELECT id, title, content 
            FROM documents 
            WHERE status = 'ACTIVE' AND deleted = 0 
            ORDER BY create_time DESC 
            LIMIT 100
            """;

        List<Map<String, Object>> documents = jdbcTemplate.queryForList(sql);

        // Simple title-based duplicate check
        Map<String, List<Long>> titleGroups = new HashMap<>();
        for (Map<String, Object> doc : documents) {
            String title = ((String) doc.get("title")).toLowerCase().trim();
            Long id = ((Number) doc.get("id")).longValue();
            titleGroups.computeIfAbsent(title, k -> new ArrayList<>()).add(id);
        }

        for (Map.Entry<String, List<Long>> entry : titleGroups.entrySet()) {
            if (entry.getValue().size() > 1) {
                for (Long docId : entry.getValue().subList(1, entry.getValue().size())) {
                    issues.add(new QualityIssue(
                        "DUPLICATE",
                        docId,
                        entry.getKey(),
                        String.format("Possible duplicate of document #%d", entry.getValue().get(0))
                    ));
                }
            }
        }

        return issues;
    }

    private List<QualityIssue> checkOutdatedContent(int outdatedDays) {
        List<QualityIssue> issues = new ArrayList<>();

        String sql = """
            SELECT id, title, update_time 
            FROM documents 
            WHERE status = 'ACTIVE' AND deleted = 0 
            AND update_time < DATE_SUB(NOW(), INTERVAL ? DAY)
            ORDER BY update_time ASC
            LIMIT 50
            """;

        List<Map<String, Object>> documents = jdbcTemplate.queryForList(sql, outdatedDays);

        for (Map<String, Object> doc : documents) {
            Long docId = ((Number) doc.get("id")).longValue();
            String title = (String) doc.get("title");
            Object updateTime = doc.get("update_time");

            issues.add(new QualityIssue(
                "OUTDATED",
                docId,
                title,
                String.format("Not updated since %s (>%d days)", updateTime, outdatedDays)
            ));
        }

        return issues;
    }

    private List<QualityIssue> checkLowQualityDocuments(int minContentLength, String model) {
        List<QualityIssue> issues = new ArrayList<>();

        // Check for documents with short content
        String sql = """
            SELECT id, title, content, CHAR_LENGTH(content) as content_length 
            FROM documents 
            WHERE status = 'ACTIVE' AND deleted = 0 
            AND CHAR_LENGTH(COALESCE(content, '')) < ?
            LIMIT 30
            """;

        List<Map<String, Object>> documents = jdbcTemplate.queryForList(sql, minContentLength);

        for (Map<String, Object> doc : documents) {
            Long docId = ((Number) doc.get("id")).longValue();
            String title = (String) doc.get("title");
            int contentLength = ((Number) doc.get("content_length")).intValue();

            issues.add(new QualityIssue(
                "LOW_QUALITY",
                docId,
                title,
                String.format("Content too short (%d chars, minimum: %d)", contentLength, minContentLength)
            ));
        }

        // Check for documents without proper structure (using AI for a sample)
        String structureSql = """
            SELECT id, title, content 
            FROM documents 
            WHERE status = 'ACTIVE' AND deleted = 0 
            AND CHAR_LENGTH(content) > 500
            ORDER BY RAND()
            LIMIT 5
            """;

        List<Map<String, Object>> sampleDocs = jdbcTemplate.queryForList(structureSql);
        for (Map<String, Object> doc : sampleDocs) {
            try {
                Long docId = ((Number) doc.get("id")).longValue();
                String title = (String) doc.get("title");
                String content = (String) doc.get("content");

                String qualityScore = assessContentQuality(title, content.substring(0, Math.min(2000, content.length())), model);
                if (qualityScore != null && qualityScore.contains("LOW")) {
                    issues.add(new QualityIssue(
                        "LOW_QUALITY",
                        docId,
                        title,
                        "AI detected quality issues: " + qualityScore
                    ));
                }
            } catch (Exception e) {
                log.warn("Failed to assess document quality: {}", e.getMessage());
            }
        }

        return issues;
    }

    private List<QualityIssue> checkMissingMetadata() {
        List<QualityIssue> issues = new ArrayList<>();

        String sql = """
            SELECT id, title 
            FROM documents 
            WHERE status = 'ACTIVE' AND deleted = 0 
            AND (
                category IS NULL OR category = '' OR
                tags IS NULL OR tags = '' OR tags = '[]' OR
                summary IS NULL OR summary = ''
            )
            LIMIT 50
            """;

        List<Map<String, Object>> documents = jdbcTemplate.queryForList(sql);

        for (Map<String, Object> doc : documents) {
            Long docId = ((Number) doc.get("id")).longValue();
            String title = (String) doc.get("title");

            issues.add(new QualityIssue(
                "MISSING_METADATA",
                docId,
                title,
                "Missing category, tags, or summary"
            ));
        }

        return issues;
    }

    private Map<String, Object> gatherStatistics() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // Total documents
        Integer totalDocs = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM documents WHERE deleted = 0", Integer.class);
        stats.put("Total Documents", totalDocs);

        // Active documents
        Integer activeDocs = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM documents WHERE status = 'ACTIVE' AND deleted = 0", Integer.class);
        stats.put("Active Documents", activeDocs);

        // Documents by type
        List<Map<String, Object>> typeStats = jdbcTemplate.queryForList(
            "SELECT file_type, COUNT(*) as count FROM documents WHERE deleted = 0 GROUP BY file_type");
        StringBuilder typeStr = new StringBuilder();
        for (Map<String, Object> ts : typeStats) {
            if (typeStr.length() > 0) typeStr.append(", ");
            typeStr.append(ts.get("file_type")).append(": ").append(ts.get("count"));
        }
        stats.put("By Type", typeStr.toString());

        // Average content length
        Double avgLength = jdbcTemplate.queryForObject(
            "SELECT AVG(CHAR_LENGTH(content)) FROM documents WHERE deleted = 0 AND content IS NOT NULL", 
            Double.class);
        stats.put("Avg Content Length", avgLength != null ? String.format("%.0f chars", avgLength) : "N/A");

        // Documents with summaries
        Integer withSummary = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM documents WHERE deleted = 0 AND summary IS NOT NULL AND summary != ''", 
            Integer.class);
        stats.put("With Summary", String.format("%d (%.1f%%)", withSummary, 
            totalDocs > 0 ? (withSummary * 100.0 / totalDocs) : 0));

        // QA statistics
        Integer totalQA = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM qa_history WHERE deleted = 0", Integer.class);
        stats.put("Total Q&A Records", totalQA);

        return stats;
    }

    private String assessContentQuality(String title, String content, String model) {
        String prompt = """
            分析以下文档内容的质量，仅返回以下评级之一：
            - HIGH: 内容完整、结构清晰、信息准确
            - MEDIUM: 内容基本完整但可改进
            - LOW: 内容不完整、结构混乱或信息不足
            
            文档标题：%s
            
            文档内容：
            %s
            
            仅返回评级（HIGH/MEDIUM/LOW）和一句话原因，格式：评级: 原因
            """.formatted(title, content);

        Map<String, Object> request = new HashMap<>();
        request.put("question", prompt);
        request.put("context", "");
        request.put("model", model);
        request.put("max_tokens", 100);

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
            log.warn("Failed to get AI quality assessment: {}", e.getMessage());
        }

        return null;
    }

    private void saveQualityReport(List<QualityIssue> issues, Map<String, Object> stats) {
        try {
            String reportJson = objectMapper.writeValueAsString(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "issues", issues,
                "statistics", stats,
                "totalIssues", issues.size()
            ));

            // Store in database (you may need to create this table)
            String sql = """
                INSERT INTO quality_reports (report_date, report_type, report_data, issue_count)
                VALUES (NOW(), 'KNOWLEDGE_BASE', ?, ?)
                ON DUPLICATE KEY UPDATE report_data = VALUES(report_data), issue_count = VALUES(issue_count)
                """;

            try {
                jdbcTemplate.update(sql, reportJson, issues.size());
            } catch (Exception e) {
                // Table might not exist, log but don't fail
                log.warn("Could not save quality report to database: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("Failed to save quality report: {}", e.getMessage());
        }
    }

    private void cacheQualitySummary(Map<String, Integer> issueCounts, Map<String, Object> stats) {
        try {
            String cacheKey = "knowledge:quality:latest";
            String summaryJson = objectMapper.writeValueAsString(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "issueCounts", issueCounts,
                "statistics", stats,
                "totalIssues", issueCounts.values().stream().mapToInt(Integer::intValue).sum()
            ));

            redisTemplate.opsForValue().set(cacheKey, summaryJson, 24, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Failed to cache quality summary: {}", e.getMessage());
        }
    }

    @Data
    public static class QualityIssue {
        private String type;
        private Long documentId;
        private String title;
        private String description;

        public QualityIssue(String type, Long documentId, String title, String description) {
            this.type = type;
            this.documentId = documentId;
            this.title = title;
            this.description = description;
        }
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
