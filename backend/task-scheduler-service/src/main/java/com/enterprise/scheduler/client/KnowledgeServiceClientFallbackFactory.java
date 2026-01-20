package com.enterprise.scheduler.client;

import com.enterprise.scheduler.client.dto.DocumentDTO;
import com.enterprise.scheduler.client.dto.QARequestDTO;
import com.enterprise.scheduler.client.dto.QAResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Knowledge Service Client Fallback Factory
 * 当服务不可用时提供降级响应
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class KnowledgeServiceClientFallbackFactory implements FallbackFactory<KnowledgeServiceClient> {

    @Override
    public KnowledgeServiceClient create(Throwable cause) {
        log.error("Knowledge Service unavailable, using fallback. Cause: {}", cause.getMessage());
        
        return new KnowledgeServiceClient() {
            
            @Override
            public QAResponseDTO ask(QARequestDTO request) {
                log.warn("Fallback: ask() called for question: {}", request.getQuestion());
                QAResponseDTO response = new QAResponseDTO();
                response.setAnswer("抱歉，知识问答服务暂时不可用，请稍后重试。");
                response.setSuccess(false);
                response.setErrorMessage("Service unavailable: " + cause.getMessage());
                return response;
            }

            @Override
            public List<DocumentDTO> getDocuments(Integer page, Integer size) {
                log.warn("Fallback: getDocuments() called");
                return Collections.emptyList();
            }

            @Override
            public DocumentDTO getDocument(Long id) {
                log.warn("Fallback: getDocument() called for id: {}", id);
                return null;
            }

            @Override
            public Map<String, Object> reindexDocument(Long id) {
                log.warn("Fallback: reindexDocument() called for id: {}", id);
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "服务不可用，无法重建索引");
                return result;
            }

            @Override
            public List<Map<String, Object>> getAgents() {
                log.warn("Fallback: getAgents() called");
                return Collections.emptyList();
            }

            @Override
            public Map<String, Object> executeAgent(Map<String, Object> request) {
                log.warn("Fallback: executeAgent() called");
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "Agent 服务不可用");
                return result;
            }

            @Override
            public Map<String, Object> getStats() {
                log.warn("Fallback: getStats() called");
                Map<String, Object> stats = new HashMap<>();
                stats.put("available", false);
                stats.put("message", "统计服务不可用");
                return stats;
            }
        };
    }
}
