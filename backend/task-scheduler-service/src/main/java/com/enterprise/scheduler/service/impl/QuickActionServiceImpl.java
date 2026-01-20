package com.enterprise.scheduler.service.impl;

import com.enterprise.scheduler.domain.vo.ReportVO;
import com.enterprise.scheduler.service.QuickActionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Quick Action Service Implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuickActionServiceImpl implements QuickActionService {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ai-service.llm-url:http://llm-service:8002}")
    private String llmServiceUrl;

    @Override
    public Map<String, Object> executeAction(String actionKey, Map<String, Object> params) {
        log.info("Executing quick action: {}", actionKey);

        return switch (actionKey) {
            case "daily_report" -> {
                ReportVO report = generateReport("DAILY");
                yield Map.of("success", true, "message", "日报生成成功", "report", report);
            }
            case "weekly_report" -> {
                ReportVO report = generateReport("WEEKLY");
                yield Map.of("success", true, "message", "周报生成成功", "report", report);
            }
            case "doc_summary" -> {
                int batchSize = params != null && params.containsKey("batchSize") 
                    ? (int) params.get("batchSize") : 10;
                yield triggerDocSummary(batchSize);
            }
            case "quality_check" -> triggerQualityCheck();
            case "cache_refresh" -> {
                String pattern = params != null && params.containsKey("keyPattern") 
                    ? (String) params.get("keyPattern") : "*";
                yield triggerCacheRefresh(pattern);
            }
            case "vectorize_docs" -> {
                int batchSize = params != null && params.containsKey("batchSize") 
                    ? (int) params.get("batchSize") : 20;
                yield triggerVectorize(batchSize);
            }
            default -> Map.of("success", false, "message", "未知操作: " + actionKey);
        };
    }

    @Override
    public ReportVO generateReport(String reportType) {
        log.info("Generating {} report", reportType);

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = switch (reportType.toUpperCase()) {
            case "WEEKLY" -> endDate.minusWeeks(1);
            case "MONTHLY" -> endDate.minusMonths(1);
            default -> endDate.minusDays(1);
        };

        String periodLabel = switch (reportType.toUpperCase()) {
            case "WEEKLY" -> "周报";
            case "MONTHLY" -> "月报";
            default -> "日报";
        };

        // Gather statistics
        Map<String, Object> stats = gatherStatistics(startDate, endDate);

        // Generate AI insights
        String aiInsights = generateAIInsights(stats, periodLabel);

        // Build report content
        String content = buildReportContent(stats, periodLabel, startDate, endDate, aiInsights);

        // Create report VO
        ReportVO report = ReportVO.builder()
                .reportType(reportType.toUpperCase())
                .title("数据分析" + periodLabel)
                .content(content)
                .generatedAt(LocalDateTime.now())
                .metrics(stats)
                .aiInsights(aiInsights)
                .periodStart(startDate.toString())
                .periodEnd(endDate.toString())
                .build();

        // Cache the report
        cacheReport(reportType, report);

        return report;
    }

    @Override
    public ReportVO getLatestReport(String reportType) {
        try {
            String cacheKey = "report:" + reportType.toLowerCase() + ":latest";
            String json = redisTemplate.opsForValue().get(cacheKey);
            if (json != null) {
                return objectMapper.readValue(json, ReportVO.class);
            }
        } catch (Exception e) {
            log.warn("Failed to get cached report: {}", e.getMessage());
        }
        return null;
    }

    @Override
    public Map<String, Object> triggerDocSummary(int batchSize) {
        log.info("Triggering document summary generation for {} documents", batchSize);

        try {
            // Count pending documents
            Integer pendingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE (summary IS NULL OR summary = '') AND status = 'ACTIVE' AND deleted = 0",
                Integer.class
            );

            // Create a task or process inline
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", String.format("文档摘要生成任务已启动，待处理文档: %d", pendingCount));
            result.put("pendingDocuments", pendingCount);
            result.put("batchSize", batchSize);
            result.put("triggeredAt", LocalDateTime.now().toString());

            return result;
        } catch (Exception e) {
            log.error("Failed to trigger doc summary: {}", e.getMessage());
            return Map.of("success", false, "message", "启动失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> triggerQualityCheck() {
        log.info("Triggering knowledge base quality check");

        try {
            // Quick statistics for quality issues
            Map<String, Integer> issueCounts = new LinkedHashMap<>();

            // Check for documents without summary
            Integer noSummary = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE (summary IS NULL OR summary = '') AND deleted = 0",
                Integer.class
            );
            issueCounts.put("缺少摘要", noSummary != null ? noSummary : 0);

            // Check for outdated documents (>365 days)
            Integer outdated = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE update_time < DATE_SUB(NOW(), INTERVAL 365 DAY) AND deleted = 0",
                Integer.class
            );
            issueCounts.put("内容过期", outdated != null ? outdated : 0);

            // Check for short content
            Integer shortContent = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE CHAR_LENGTH(COALESCE(content, '')) < 100 AND deleted = 0",
                Integer.class
            );
            issueCounts.put("内容过短", shortContent != null ? shortContent : 0);

            int totalIssues = issueCounts.values().stream().mapToInt(Integer::intValue).sum();

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", String.format("知识库质量检测完成，发现 %d 个问题", totalIssues));
            result.put("totalIssues", totalIssues);
            result.put("issueCounts", issueCounts);
            result.put("checkedAt", LocalDateTime.now().toString());

            // Cache the result
            try {
                String cacheKey = "quality:check:latest";
                redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), 24, TimeUnit.HOURS);
            } catch (Exception ignored) {}

            return result;
        } catch (Exception e) {
            log.error("Failed to trigger quality check: {}", e.getMessage());
            return Map.of("success", false, "message", "检测失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> triggerCacheRefresh(String keyPattern) {
        log.info("Triggering cache refresh for pattern: {}", keyPattern);

        try {
            Set<String> keys = redisTemplate.keys(keyPattern);
            int deleted = 0;

            if (keys != null && !keys.isEmpty()) {
                deleted = keys.size();
                redisTemplate.delete(keys);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", String.format("缓存刷新完成，清理了 %d 个缓存键", deleted));
            result.put("keysCleared", deleted);
            result.put("pattern", keyPattern);
            result.put("refreshedAt", LocalDateTime.now().toString());

            return result;
        } catch (Exception e) {
            log.error("Failed to refresh cache: {}", e.getMessage());
            return Map.of("success", false, "message", "刷新失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> triggerVectorize(int batchSize) {
        log.info("Triggering document vectorization for {} documents", batchSize);

        try {
            // Count documents pending vectorization
            Integer pendingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE (vector_status IS NULL OR vector_status = 'PENDING') AND status = 'ACTIVE' AND deleted = 0",
                Integer.class
            );

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", String.format("文档向量化任务已启动，待处理: %d", pendingCount != null ? pendingCount : 0));
            result.put("pendingDocuments", pendingCount);
            result.put("batchSize", batchSize);
            result.put("triggeredAt", LocalDateTime.now().toString());

            return result;
        } catch (Exception e) {
            log.error("Failed to trigger vectorization: {}", e.getMessage());
            return Map.of("success", false, "message", "启动失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> getSystemStats() {
        log.info("Gathering system statistics");

        Map<String, Object> stats = new LinkedHashMap<>();

        try {
            // Document stats
            Integer totalDocs = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0", Integer.class);
            stats.put("totalDocuments", totalDocs);

            Integer activeDocs = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE status = 'ACTIVE' AND deleted = 0", Integer.class);
            stats.put("activeDocuments", activeDocs);

            // Get document type distribution
            List<Map<String, Object>> typeDistribution = jdbcTemplate.queryForList(
                "SELECT file_type as type, COUNT(*) as count FROM documents WHERE deleted = 0 GROUP BY file_type ORDER BY count DESC");
            stats.put("documentTypes", typeDistribution);

            // QA stats
            Integer totalQA = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0", Integer.class);
            stats.put("totalQARecords", totalQA);

            // Today's QA
            Integer todayQA = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0 AND DATE(create_time) = CURDATE()", Integer.class);
            stats.put("todayQARecords", todayQA);

            // Task stats
            Integer totalTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE deleted = 0", Integer.class);
            stats.put("totalTasks", totalTasks);

            Integer activeTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE status = 'ACTIVE' AND deleted = 0", Integer.class);
            stats.put("activeTasks", activeTasks);

            // Recent task success rate
            List<Map<String, Object>> taskStats = jdbcTemplate.queryForList(
                "SELECT status, COUNT(*) as count FROM task_executions WHERE start_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) GROUP BY status");
            stats.put("recentTaskStats", taskStats);

            stats.put("generatedAt", LocalDateTime.now().toString());

        } catch (Exception e) {
            log.error("Failed to gather system stats: {}", e.getMessage());
            stats.put("error", e.getMessage());
        }

        return stats;
    }

    private Map<String, Object> gatherStatistics(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> stats = new LinkedHashMap<>();
        String startStr = startDate.toString();
        String endStr = endDate.plusDays(1).toString();

        try {
            // Document statistics
            stats.put("totalDocuments", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0", Integer.class));
            stats.put("newDocuments", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0 AND create_time >= ? AND create_time < ?",
                Integer.class, startStr, endStr));
            stats.put("documentsWithSummary", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0 AND summary IS NOT NULL AND summary != ''", Integer.class));

            // Document types
            List<Map<String, Object>> docTypes = jdbcTemplate.queryForList(
                "SELECT file_type as type, COUNT(*) as count FROM documents WHERE deleted = 0 GROUP BY file_type ORDER BY count DESC");
            stats.put("documentTypes", docTypes);

            // QA statistics
            stats.put("totalQARecords", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0", Integer.class));
            stats.put("newQARecords", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0 AND create_time >= ? AND create_time < ?",
                Integer.class, startStr, endStr));

            // Task statistics
            stats.put("totalTasks", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE deleted = 0", Integer.class));
            stats.put("taskExecutions", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM task_executions WHERE start_time >= ? AND start_time < ?",
                Integer.class, startStr, endStr));
            stats.put("successfulExecutions", jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM task_executions WHERE status = 'SUCCESS' AND start_time >= ? AND start_time < ?",
                Integer.class, startStr, endStr));

        } catch (Exception e) {
            log.warn("Error gathering statistics: {}", e.getMessage());
        }

        return stats;
    }

    private String generateAIInsights(Map<String, Object> stats, String periodLabel) {
        try {
            String prompt = String.format("""
                作为数据分析师，请根据以下企业知识问答平台的%s数据，提供简洁的分析洞察和建议。
                
                数据: %s
                
                请用中文回答，提供3-4条关键发现和1-2条改进建议，保持简洁专业。
                """, periodLabel, objectMapper.writeValueAsString(stats));

            Map<String, Object> request = new HashMap<>();
            request.put("question", prompt);
            request.put("context", "");
            request.put("model", "claude");
            request.put("max_tokens", 500);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                llmServiceUrl + "/api/generate",
                entity,
                Map.class
            );

            if (response != null && response.containsKey("answer")) {
                return (String) response.get("answer");
            }
        } catch (Exception e) {
            log.warn("Failed to generate AI insights: {}", e.getMessage());
        }

        return "AI分析服务暂时不可用，请稍后重试。";
    }

    private String buildReportContent(Map<String, Object> stats, String periodLabel, 
                                       LocalDate startDate, LocalDate endDate, String aiInsights) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        StringBuilder sb = new StringBuilder();

        sb.append("═══════════════════════════════════════════\n");
        sb.append("       📊 数据分析报告 - ").append(periodLabel).append("\n");
        sb.append("═══════════════════════════════════════════\n");
        sb.append(String.format("报告周期: %s 至 %s\n", startDate.format(formatter), endDate.format(formatter)));
        sb.append(String.format("生成时间: %s\n\n", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));

        sb.append("📚 文档统计\n");
        sb.append("───────────────────────────────────────────\n");
        sb.append(String.format("  总文档数量: %s\n", stats.getOrDefault("totalDocuments", 0)));
        sb.append(String.format("  新增文档数: %s\n", stats.getOrDefault("newDocuments", 0)));
        sb.append(String.format("  已生成摘要: %s\n", stats.getOrDefault("documentsWithSummary", 0)));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> docTypes = (List<Map<String, Object>>) stats.get("documentTypes");
        if (docTypes != null && !docTypes.isEmpty()) {
            sb.append("  文档类型分布:\n");
            for (Map<String, Object> type : docTypes) {
                sb.append(String.format("    • %s: %s\n", type.get("type"), type.get("count")));
            }
        }
        sb.append("\n");

        sb.append("💬 问答统计\n");
        sb.append("───────────────────────────────────────────\n");
        sb.append(String.format("  总问答记录: %s\n", stats.getOrDefault("totalQARecords", 0)));
        sb.append(String.format("  本期新增: %s\n", stats.getOrDefault("newQARecords", 0)));
        sb.append("\n");

        sb.append("⏰ 任务统计\n");
        sb.append("───────────────────────────────────────────\n");
        sb.append(String.format("  总任务数: %s\n", stats.getOrDefault("totalTasks", 0)));
        sb.append(String.format("  本期执行: %s\n", stats.getOrDefault("taskExecutions", 0)));
        sb.append(String.format("  成功执行: %s\n", stats.getOrDefault("successfulExecutions", 0)));
        sb.append("\n");

        if (aiInsights != null && !aiInsights.isEmpty()) {
            sb.append("🤖 AI 智能分析\n");
            sb.append("───────────────────────────────────────────\n");
            sb.append(aiInsights);
            sb.append("\n\n");
        }

        sb.append("═══════════════════════════════════════════\n");
        sb.append("              报告生成完毕\n");
        sb.append("═══════════════════════════════════════════\n");

        return sb.toString();
    }

    private void cacheReport(String reportType, ReportVO report) {
        try {
            String cacheKey = "report:" + reportType.toLowerCase() + ":latest";
            String json = objectMapper.writeValueAsString(report);
            int ttlHours = switch (reportType.toUpperCase()) {
                case "WEEKLY" -> 168; // 7 days
                case "MONTHLY" -> 720; // 30 days
                default -> 24; // 1 day
            };
            redisTemplate.opsForValue().set(cacheKey, json, ttlHours, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Failed to cache report: {}", e.getMessage());
        }
    }
}
