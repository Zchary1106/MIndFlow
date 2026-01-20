package com.enterprise.knowledge.agent.tool;

import com.enterprise.knowledge.service.VectorStoreService;
import com.enterprise.knowledge.service.VectorStoreService.VectorSearchResult;
import com.enterprise.knowledge.client.AIServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识库搜索工具
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeSearchTool implements Tool {

    private final VectorStoreService vectorStoreService;
    private final AIServiceClient aiServiceClient;

    @Override
    public String getName() {
        return "knowledge_search";
    }

    @Override
    public String getDescription() {
        return "在知识库中搜索相关文档和信息。当需要查找特定知识、文档内容或回答基于知识库的问题时使用此工具。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            ToolParameter.builder()
                .name("query")
                .type("string")
                .description("搜索查询词")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("top_k")
                .type("number")
                .description("返回结果数量")
                .required(false)
                .defaultValue(5)
                .build(),
            ToolParameter.builder()
                .name("knowledge_base_id")
                .type("number")
                .description("指定知识库ID，不指定则搜索所有知识库")
                .required(false)
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String query = (String) params.get("query");
            int topK = params.containsKey("top_k") ? ((Number) params.get("top_k")).intValue() : 5;
            
            log.info("Knowledge search: query={}, topK={}", query, topK);
            
            // Get embedding for query
            float[] queryEmbedding = aiServiceClient.getEmbedding(query);
            
            // Search similar documents in vector store
            List<VectorSearchResult> results = vectorStoreService.searchSimilar(queryEmbedding, topK);
            
            if (results.isEmpty()) {
                return ToolResult.success("未找到相关文档");
            }
            
            // Format results
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("搜索 \"%s\" 找到 %d 条相关结果:\n\n", query, results.size()));
            
            for (int i = 0; i < results.size(); i++) {
                VectorSearchResult r = results.get(i);
                sb.append(String.format("%d. [文档ID: %d] 相关度: %.2f\n", 
                    i + 1, r.getDocumentId(), r.getScore()));
                String content = r.getContent();
                if (content.length() > 200) {
                    content = content.substring(0, 200) + "...";
                }
                sb.append("   ").append(content).append("\n\n");
            }
            
            return ToolResult.success(sb.toString());
        } catch (Exception e) {
            log.error("Knowledge search failed", e);
            return ToolResult.failure("搜索失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "knowledge_search({\"query\": \"如何配置数据库连接\", \"top_k\": 3})";
    }
}
