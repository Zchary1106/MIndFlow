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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Data Analysis Report Job
 * Uses AI to generate comprehensive data analysis reports
 * 
 * Report Types:
 * 1. DAILY - Daily usage and activity report
 * 2. WEEKLY - Weekly trend analysis
 * 3. MONTHLY - Monthly performance summary
 * 4. CUSTOM - Custom date range analysis
 * 
 * Config example:
 * {
 *   "reportType": "DAILY",
 *   "includeAIInsights": true,
 *   "sendEmail": false,
 *   "emailRecipients": ["admin@company.com"],
 *   "model": "claude"
 * }
 */
@Slf4j
@Component
public class DataAnalysisReportJob extends BaseJob {

    @Value("${ai-service.llm-url:http://llm-service:8000}")
    private String llmServiceUrl;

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

        String reportType = configNode.has("reportType") 
            ? configNode.get("reportType").asText() : "DAILY";
        boolean includeAIInsights = !configNode.has("includeAIInsights") 
            || configNode.get("includeAIInsights").asBoolean();
        String model = configNode.has("model") 
            ? configNode.get("model").asText() : "claude";

        log.info("Starting data analysis report job. Type: {}", reportType);

        // Determine date range based on report type
        LocalDate endDate = LocalDate.now();
        LocalDate startDate;
        String periodLabel;

        switch (reportType.toUpperCase()) {
            case "WEEKLY":
                startDate = endDate.minusWeeks(1);
                periodLabel = "Weekly Report";
                break;
            case "MONTHLY":
                startDate = endDate.minusMonths(1);
                periodLabel = "Monthly Report";
                break;
            case "DAILY":
            default:
                startDate = endDate.minusDays(1);
                periodLabel = "Daily Report";
                break;
        }

        // Gather all metrics
        ReportData reportData = gatherReportData(startDate, endDate);

        // Generate AI insights if enabled
        String aiInsights = null;
        if (includeAIInsights) {
            aiInsights = generateAIInsights(reportData, periodLabel, model);
        }

        // Build the report
        String report = buildReport(reportData, periodLabel, startDate, endDate, aiInsights);

        // Cache report for dashboard
        cacheReport(reportType, report, reportData);

        // Save to database
        saveReportToDatabase(reportType, startDate, endDate, report, reportData);

        return report;
    }

    private ReportData gatherReportData(LocalDate startDate, LocalDate endDate) {
        ReportData data = new ReportData();

        String startStr = startDate.toString();
        String endStr = endDate.plusDays(1).toString();

        // Document Statistics
        try {
            data.totalDocuments = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0", Integer.class);
            
            data.newDocuments = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0 AND create_time >= ? AND create_time < ?",
                Integer.class, startStr, endStr);

            data.documentsWithSummary = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM documents WHERE deleted = 0 AND summary IS NOT NULL AND summary != ''",
                Integer.class);

            // Document types distribution
            List<Map<String, Object>> typeStats = jdbcTemplate.queryForList(
                "SELECT file_type, COUNT(*) as count FROM documents WHERE deleted = 0 GROUP BY file_type ORDER BY count DESC");
            data.documentsByType = new LinkedHashMap<>();
            for (Map<String, Object> row : typeStats) {
                String type = (String) row.get("file_type");
                Integer count = ((Number) row.get("count")).intValue();
                data.documentsByType.put(type != null ? type : "unknown", count);
            }
        } catch (Exception e) {
            log.warn("Error gathering document statistics: {}", e.getMessage());
        }

        // Q&A Statistics
        try {
            data.totalQARecords = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0", Integer.class);

            data.newQARecords = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM qa_history WHERE deleted = 0 AND create_time >= ? AND create_time < ?",
                Integer.class, startStr, endStr);

            // Average response quality (if rating exists)
            try {
                Double avgRating = jdbcTemplate.queryForObject(
                    "SELECT AVG(rating) FROM qa_history WHERE deleted = 0 AND rating IS NOT NULL AND create_time >= ? AND create_time < ?",
                    Double.class, startStr, endStr);
                data.avgResponseRating = avgRating != null ? avgRating : 0.0;
            } catch (Exception e) {
                data.avgResponseRating = 0.0;
            }

            // Questions per day trend
            List<Map<String, Object>> dailyQA = jdbcTemplate.queryForList(
                "SELECT DATE(create_time) as date, COUNT(*) as count FROM qa_history " +
                "WHERE deleted = 0 AND create_time >= ? AND create_time < ? " +
                "GROUP BY DATE(create_time) ORDER BY date",
                startStr, endStr);
            data.questionsPerDay = new LinkedHashMap<>();
            for (Map<String, Object> row : dailyQA) {
                String date = row.get("date").toString();
                Integer count = ((Number) row.get("count")).intValue();
                data.questionsPerDay.put(date, count);
            }
        } catch (Exception e) {
            log.warn("Error gathering Q&A statistics: {}", e.getMessage());
        }

        // Task Statistics
        try {
            data.totalTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE deleted = 0", Integer.class);

            data.activeTasks = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE deleted = 0 AND status = 'ACTIVE'", Integer.class);

            // Task executions in period
            data.taskExecutions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM task_executions WHERE start_time >= ? AND start_time < ?",
                Integer.class, startStr, endStr);

            data.successfulExecutions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM task_executions WHERE status = 'SUCCESS' AND start_time >= ? AND start_time < ?",
                Integer.class, startStr, endStr);

            data.failedExecutions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM task_executions WHERE status = 'FAILED' AND start_time >= ? AND start_time < ?",
                Integer.class, startStr, endStr);

            // Average execution time
            try {
                Double avgDuration = jdbcTemplate.queryForObject(
                    "SELECT AVG(duration_ms) FROM task_executions WHERE start_time >= ? AND start_time < ?",
                    Double.class, startStr, endStr);
                data.avgTaskDurationMs = avgDuration != null ? avgDuration : 0.0;
            } catch (Exception e) {
                data.avgTaskDurationMs = 0.0;
            }
        } catch (Exception e) {
            log.warn("Error gathering task statistics: {}", e.getMessage());
        }

        // User Statistics
        try {
            data.totalUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE deleted = 0", Integer.class);

            data.activeUsers = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT user_id) FROM qa_history WHERE deleted = 0 AND create_time >= ? AND create_time < ?",
                Integer.class, startStr, endStr);
        } catch (Exception e) {
            log.warn("Error gathering user statistics: {}", e.getMessage());
            data.totalUsers = 0;
            data.activeUsers = 0;
        }

        // Popular questions/topics
        try {
            List<Map<String, Object>> topQuestions = jdbcTemplate.queryForList(
                "SELECT question, COUNT(*) as count FROM qa_history " +
                "WHERE deleted = 0 AND create_time >= ? AND create_time < ? " +
                "GROUP BY question ORDER BY count DESC LIMIT 10",
                startStr, endStr);
            data.topQuestions = new ArrayList<>();
            for (Map<String, Object> row : topQuestions) {
                String q = (String) row.get("question");
                if (q != null && q.length() > 100) q = q.substring(0, 100) + "...";
                Integer count = ((Number) row.get("count")).intValue();
                data.topQuestions.add(q + " (" + count + " times)");
            }
        } catch (Exception e) {
            log.warn("Error gathering popular questions: {}", e.getMessage());
            data.topQuestions = new ArrayList<>();
        }

        return data;
    }

    private String generateAIInsights(ReportData data, String periodLabel, String model) {
        try {
            String dataJson = objectMapper.writeValueAsString(data);
            
            String prompt = String.format("""
                作为数据分析师，请分析以下企业知识问答平台的%s数据，并提供专业的洞察和建议。
                
                数据摘要：
                %s
                
                请提供：
                1. 关键发现（3-5点）
                2. 趋势分析
                3. 潜在问题或风险
                4. 改进建议（2-3条具体可行的建议）
                
                用中文回答，保持专业简洁。
                """, periodLabel, dataJson);

            Map<String, Object> request = new HashMap<>();
            request.put("question", prompt);
            request.put("context", "");
            request.put("model", model);
            request.put("max_tokens", 1000);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            LLMResponse response = restTemplate.postForObject(
                llmServiceUrl + "/api/generate",
                entity,
                LLMResponse.class
            );

            if (response != null && response.getAnswer() != null) {
                return response.getAnswer().trim();
            }
        } catch (Exception e) {
            log.warn("Failed to generate AI insights: {}", e.getMessage());
        }

        return null;
    }

    private String buildReport(ReportData data, String periodLabel, LocalDate startDate, 
                               LocalDate endDate, String aiInsights) {
        StringBuilder report = new StringBuilder();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        report.append("═══════════════════════════════════════════\n");
        report.append("       📊 数据分析报告 - ").append(periodLabel).append("\n");
        report.append("═══════════════════════════════════════════\n");
        report.append(String.format("报告周期: %s 至 %s\n", startDate.format(formatter), endDate.format(formatter)));
        report.append(String.format("生成时间: %s\n\n", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));

        // Document Section
        report.append("📚 文档统计\n");
        report.append("───────────────────────────────────────────\n");
        report.append(String.format("  总文档数量: %d\n", nullSafe(data.totalDocuments)));
        report.append(String.format("  新增文档数: %d\n", nullSafe(data.newDocuments)));
        report.append(String.format("  已生成摘要: %d (%.1f%%)\n", 
            nullSafe(data.documentsWithSummary),
            data.totalDocuments > 0 ? (data.documentsWithSummary * 100.0 / data.totalDocuments) : 0));
        if (data.documentsByType != null && !data.documentsByType.isEmpty()) {
            report.append("  文档类型分布:\n");
            for (Map.Entry<String, Integer> entry : data.documentsByType.entrySet()) {
                report.append(String.format("    • %s: %d\n", entry.getKey(), entry.getValue()));
            }
        }
        report.append("\n");

        // Q&A Section
        report.append("💬 问答统计\n");
        report.append("───────────────────────────────────────────\n");
        report.append(String.format("  总问答记录: %d\n", nullSafe(data.totalQARecords)));
        report.append(String.format("  本期新增: %d\n", nullSafe(data.newQARecords)));
        report.append(String.format("  平均满意度: %.2f / 5.0\n", data.avgResponseRating));
        if (data.questionsPerDay != null && !data.questionsPerDay.isEmpty()) {
            report.append("  每日问答量:\n");
            for (Map.Entry<String, Integer> entry : data.questionsPerDay.entrySet()) {
                report.append(String.format("    • %s: %d 条\n", entry.getKey(), entry.getValue()));
            }
        }
        report.append("\n");

        // Task Section
        report.append("⏰ 任务调度统计\n");
        report.append("───────────────────────────────────────────\n");
        report.append(String.format("  总任务数: %d (活跃: %d)\n", nullSafe(data.totalTasks), nullSafe(data.activeTasks)));
        report.append(String.format("  本期执行次数: %d\n", nullSafe(data.taskExecutions)));
        report.append(String.format("  成功: %d | 失败: %d\n", 
            nullSafe(data.successfulExecutions), nullSafe(data.failedExecutions)));
        if (data.taskExecutions > 0) {
            double successRate = (data.successfulExecutions * 100.0) / data.taskExecutions;
            report.append(String.format("  成功率: %.1f%%\n", successRate));
        }
        report.append(String.format("  平均执行时长: %.0f ms\n", data.avgTaskDurationMs));
        report.append("\n");

        // User Section
        report.append("👥 用户统计\n");
        report.append("───────────────────────────────────────────\n");
        report.append(String.format("  总用户数: %d\n", nullSafe(data.totalUsers)));
        report.append(String.format("  本期活跃用户: %d\n", nullSafe(data.activeUsers)));
        report.append("\n");

        // Popular Questions
        if (data.topQuestions != null && !data.topQuestions.isEmpty()) {
            report.append("🔥 热门问题 TOP 10\n");
            report.append("───────────────────────────────────────────\n");
            int rank = 1;
            for (String q : data.topQuestions) {
                report.append(String.format("  %d. %s\n", rank++, q));
            }
            report.append("\n");
        }

        // AI Insights
        if (aiInsights != null && !aiInsights.isEmpty()) {
            report.append("🤖 AI 智能分析\n");
            report.append("───────────────────────────────────────────\n");
            report.append(aiInsights);
            report.append("\n\n");
        }

        report.append("═══════════════════════════════════════════\n");
        report.append("              报告生成完毕\n");
        report.append("═══════════════════════════════════════════\n");

        return report.toString();
    }

    private int nullSafe(Integer value) {
        return value != null ? value : 0;
    }

    private void cacheReport(String reportType, String report, ReportData data) {
        try {
            String cacheKey = "analytics:report:" + reportType.toLowerCase() + ":latest";
            
            Map<String, Object> cacheData = new HashMap<>();
            cacheData.put("reportType", reportType);
            cacheData.put("generatedAt", LocalDateTime.now().toString());
            cacheData.put("report", report);
            cacheData.put("metrics", data);

            String json = objectMapper.writeValueAsString(cacheData);
            redisTemplate.opsForValue().set(cacheKey, json, 
                reportType.equals("DAILY") ? 24 : reportType.equals("WEEKLY") ? 168 : 720, 
                TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Failed to cache report: {}", e.getMessage());
        }
    }

    private void saveReportToDatabase(String reportType, LocalDate startDate, LocalDate endDate, 
                                      String report, ReportData data) {
        try {
            String metricsJson = objectMapper.writeValueAsString(data);
            
            String sql = """
                INSERT INTO analytics_reports (report_type, start_date, end_date, report_content, metrics_json, create_time)
                VALUES (?, ?, ?, ?, ?, NOW())
                """;

            try {
                jdbcTemplate.update(sql, reportType, startDate, endDate, report, metricsJson);
            } catch (Exception e) {
                log.warn("Could not save report to database (table may not exist): {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("Failed to save report: {}", e.getMessage());
        }
    }

    @Data
    public static class ReportData {
        // Document metrics
        private Integer totalDocuments = 0;
        private Integer newDocuments = 0;
        private Integer documentsWithSummary = 0;
        private Map<String, Integer> documentsByType = new LinkedHashMap<>();

        // Q&A metrics
        private Integer totalQARecords = 0;
        private Integer newQARecords = 0;
        private Double avgResponseRating = 0.0;
        private Map<String, Integer> questionsPerDay = new LinkedHashMap<>();
        private List<String> topQuestions = new ArrayList<>();

        // Task metrics
        private Integer totalTasks = 0;
        private Integer activeTasks = 0;
        private Integer taskExecutions = 0;
        private Integer successfulExecutions = 0;
        private Integer failedExecutions = 0;
        private Double avgTaskDurationMs = 0.0;

        // User metrics
        private Integer totalUsers = 0;
        private Integer activeUsers = 0;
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
