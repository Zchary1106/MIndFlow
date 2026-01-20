package com.enterprise.knowledge.agent.tool;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 数据分析工具
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataAnalysisTool implements Tool {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public String getName() {
        return "data_analysis";
    }

    @Override
    public String getDescription() {
        return "执行数据分析任务。可以分析系统数据、生成统计报告、识别数据趋势和异常。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            ToolParameter.builder()
                .name("analysis_type")
                .type("string")
                .description("分析类型")
                .required(true)
                .enumValues(Arrays.asList("statistics", "trend", "anomaly", "comparison"))
                .build(),
            ToolParameter.builder()
                .name("data_source")
                .type("string")
                .description("数据来源")
                .required(true)
                .enumValues(Arrays.asList("documents", "qa_history", "tasks", "users"))
                .build(),
            ToolParameter.builder()
                .name("time_range")
                .type("string")
                .description("时间范围")
                .required(false)
                .enumValues(Arrays.asList("today", "week", "month", "quarter", "year"))
                .defaultValue("month")
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String analysisType = (String) params.get("analysis_type");
            String dataSource = (String) params.get("data_source");
            String timeRange = (String) params.getOrDefault("time_range", "month");
            
            log.info("Data analysis: type={}, source={}, range={}", 
                analysisType, dataSource, timeRange);
            
            // Calculate date range
            LocalDate endDate = LocalDate.now();
            LocalDate startDate;
            switch (timeRange) {
                case "today": startDate = endDate; break;
                case "week": startDate = endDate.minusWeeks(1); break;
                case "quarter": startDate = endDate.minusMonths(3); break;
                case "year": startDate = endDate.minusYears(1); break;
                default: startDate = endDate.minusMonths(1); // month
            }
            
            String tableName = mapDataSourceToTable(dataSource);
            String dateFormat = startDate.format(DateTimeFormatter.ISO_DATE);
            
            StringBuilder result = new StringBuilder();
            result.append(String.format("数据分析报告 (%s - %s - %s):\n\n", analysisType, dataSource, timeRange));
            
            // Get total count
            String countSql = String.format("SELECT COUNT(*) FROM %s WHERE created_at >= '%s'", tableName, dateFormat);
            Long totalCount = jdbcTemplate.queryForObject(countSql, Long.class);
            result.append(String.format("• 总记录数: %,d\n", totalCount != null ? totalCount : 0));
            
            // Get count from previous period for growth calculation
            LocalDate prevStartDate = startDate.minusDays(java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate));
            String prevCountSql = String.format("SELECT COUNT(*) FROM %s WHERE created_at >= '%s' AND created_at < '%s'", 
                tableName, prevStartDate.format(DateTimeFormatter.ISO_DATE), dateFormat);
            Long prevCount = jdbcTemplate.queryForObject(prevCountSql, Long.class);
            
            if (prevCount != null && prevCount > 0) {
                double growth = ((double)(totalCount - prevCount) / prevCount) * 100;
                result.append(String.format("• 增长率: %+.1f%%\n", growth));
            } else {
                result.append("• 增长率: N/A (无历史数据)\n");
            }
            
            // Activity level based on daily average
            long days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
            double dailyAvg = totalCount != null ? (double) totalCount / days : 0;
            String activityLevel = dailyAvg > 100 ? "高" : (dailyAvg > 10 ? "中" : "低");
            result.append(String.format("• 活跃度: %s (日均 %.1f)\n", activityLevel, dailyAvg));
            
            result.append(String.format("\n分析时间范围: %s 至 %s", dateFormat, endDate.format(DateTimeFormatter.ISO_DATE)));
            
            return ToolResult.success(result.toString());
        } catch (Exception e) {
            log.error("Data analysis failed", e);
            return ToolResult.failure("数据分析失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "data_analysis({\"analysis_type\": \"trend\", \"data_source\": \"qa_history\", \"time_range\": \"week\"})";
    }
    
    /**
     * Map data source name to actual table name
     */
    private String mapDataSourceToTable(String dataSource) {
        switch (dataSource) {
            case "documents": return "document";
            case "qa_history": return "qa_history";
            case "tasks": return "task";
            case "users": return "user";
            default: return "document";
        }
    }
}
