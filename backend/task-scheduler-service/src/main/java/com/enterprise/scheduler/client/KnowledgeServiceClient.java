package com.enterprise.scheduler.client;

import com.enterprise.scheduler.client.dto.DocumentDTO;
import com.enterprise.scheduler.client.dto.QARequestDTO;
import com.enterprise.scheduler.client.dto.QAResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Knowledge QA Service Feign Client
 * 使用 OpenFeign 调用知识问答服务
 * 
 * @author Enterprise AI Team
 */
@FeignClient(
    name = "knowledge-qa-service",
    fallbackFactory = KnowledgeServiceClientFallbackFactory.class,
    configuration = FeignConfig.class
)
public interface KnowledgeServiceClient {

    /**
     * 发送问答请求
     */
    @PostMapping("/api/qa/ask")
    QAResponseDTO ask(@RequestBody QARequestDTO request);

    /**
     * 获取文档列表
     */
    @GetMapping("/api/documents")
    List<DocumentDTO> getDocuments(
        @RequestParam(value = "page", required = false) Integer page,
        @RequestParam(value = "size", required = false) Integer size
    );

    /**
     * 获取文档详情
     */
    @GetMapping("/api/documents/{id}")
    DocumentDTO getDocument(@PathVariable("id") Long id);

    /**
     * 触发文档重新索引
     */
    @PostMapping("/api/documents/{id}/reindex")
    Map<String, Object> reindexDocument(@PathVariable("id") Long id);

    /**
     * 获取 Agent 列表
     */
    @GetMapping("/api/agent/list")
    List<Map<String, Object>> getAgents();

    /**
     * 执行 Agent 任务
     */
    @PostMapping("/api/agent/execute")
    Map<String, Object> executeAgent(@RequestBody Map<String, Object> request);

    /**
     * 获取知识库统计
     */
    @GetMapping("/api/qa/stats")
    Map<String, Object> getStats();
}
