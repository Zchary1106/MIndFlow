package com.enterprise.knowledge.agent.tool;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SQL 查询工具
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SqlQueryTool implements Tool {

    private final JdbcTemplate jdbcTemplate;
    
    // Whitelist of allowed tables for security
    private static final List<String> ALLOWED_TABLES = Arrays.asList(
        "document", "qa_history", "task", "task_execution"
    );

    @Override
    public String getName() {
        return "sql_query";
    }

    @Override
    public String getDescription() {
        return "执行 SQL 查询获取数据。支持 SELECT 查询，用于获取数据库中的数据进行分析。注意：仅支持只读查询。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            ToolParameter.builder()
                .name("query")
                .type("string")
                .description("SQL 查询语句 (仅支持 SELECT)")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("limit")
                .type("number")
                .description("结果数量限制")
                .required(false)
                .defaultValue(100)
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String query = (String) params.get("query");
            int limit = params.containsKey("limit") ? 
                ((Number) params.get("limit")).intValue() : 100;
            
            // 安全检查
            if (!query.trim().toUpperCase().startsWith("SELECT")) {
                return ToolResult.failure("仅支持 SELECT 查询");
            }
            
            // 检查危险操作
            String upperQuery = query.toUpperCase();
            if (upperQuery.contains("DROP") || upperQuery.contains("DELETE") || 
                upperQuery.contains("UPDATE") || upperQuery.contains("INSERT") ||
                upperQuery.contains("TRUNCATE") || upperQuery.contains("ALTER")) {
                return ToolResult.failure("不允许执行修改操作");
            }
            
            log.info("SQL query: {}, limit={}", query, limit);
            
            // Add LIMIT clause if not present
            String finalQuery = query.trim();
            if (!finalQuery.toUpperCase().contains("LIMIT")) {
                finalQuery = finalQuery.replaceAll(";$", "") + " LIMIT " + limit;
            }
            
            // Execute query
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(finalQuery);
            
            if (rows.isEmpty()) {
                return ToolResult.success("查询结果为空");
            }
            
            // Format results as table
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("查询结果 (共 %d 条记录):\n\n", rows.size()));
            
            // Get column names
            List<String> columns = rows.get(0).keySet().stream().collect(Collectors.toList());
            
            // Header
            sb.append("| ").append(String.join(" | ", columns)).append(" |\n");
            sb.append("|").append(columns.stream().map(c -> "---").collect(Collectors.joining("|"))).append("|\n");
            
            // Data rows
            for (Map<String, Object> row : rows) {
                sb.append("| ");
                sb.append(columns.stream()
                    .map(col -> String.valueOf(row.get(col)))
                    .collect(Collectors.joining(" | ")));
                sb.append(" |\n");
            }
            
            return ToolResult.success(sb.toString());
        } catch (Exception e) {
            log.error("SQL query failed", e);
            return ToolResult.failure("查询失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "sql_query({\"query\": \"SELECT id, name FROM documents WHERE status = 1\", \"limit\": 10})";
    }
}
