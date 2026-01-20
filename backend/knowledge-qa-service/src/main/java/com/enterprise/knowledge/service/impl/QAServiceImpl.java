package com.enterprise.knowledge.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.common.redis.constant.CacheConstants;
import com.enterprise.common.redis.service.HotDataCacheService;
import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.entity.QAHistory;
import com.enterprise.knowledge.mapper.QAHistoryMapper;
import com.enterprise.knowledge.service.QAService;
import com.enterprise.knowledge.service.VectorStoreService;
import com.enterprise.knowledge.service.VectorStoreService.VectorSearchResult;
import com.enterprise.knowledge.domain.vo.QAResponseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * QA Service Implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QAServiceImpl implements QAService {

    private final QAHistoryMapper qaHistoryMapper;
    private final AIServiceClient aiServiceClient;
    private final HotDataCacheService hotDataCacheService;
    private final VectorStoreService vectorStoreService;

    @Value("${rag.top-k:5}")
    private int topK;

    @Override
    @Cacheable(value = CacheConstants.CACHE_QA, key = "#request.question", unless = "#result == null")
    public QAResponseVO ask(QARequestDTO request) {
        long startTime = System.currentTimeMillis();

        // Record hot question access
        hotDataCacheService.incrementRankingScore("questions:hot", request.getQuestion(), 1);

        try {
            // Step 1: Get question embedding
            log.info("Getting embedding for question: {}", request.getQuestion());
            float[] questionEmbedding = aiServiceClient.getEmbedding(request.getQuestion());

            if (questionEmbedding.length == 0) {
                throw new BusinessException(500, "Failed to get question embedding");
            }

            // Step 2: Search similar documents using vector store
            List<VectorSearchResult> searchResults = vectorStoreService.searchSimilar(questionEmbedding, topK);
            
            List<String> relevantDocs = searchResults.stream()
                    .map(VectorSearchResult::getContent)
                    .collect(Collectors.toList());
            
            log.info("Found {} relevant documents for question", relevantDocs.size());

            // Step 3: Build context from relevant documents
            String context;
            if (relevantDocs.isEmpty()) {
                context = "No relevant documents found in the knowledge base. Please provide a general answer based on your knowledge.";
                log.warn("No relevant documents found, using general context");
            } else {
                context = buildContextFromDocs(searchResults);
            }

            // Step 4: Generate answer using LLM
            log.info("Generating answer using model: {}", request.getModel());
            AIServiceClient.LLMResponse llmResponse = aiServiceClient.generateAnswer(
                    request.getQuestion(),
                    context,
                    request.getModel(),
                    request.getMaxTokens()
            );

            int responseTimeMs = (int) (System.currentTimeMillis() - startTime);

            // Step 5: Save to history
            saveHistory(request.getUserId(), request.getQuestion(), llmResponse.getAnswer(),
                    relevantDocs, request.getModel(), llmResponse.getTokensUsed(), responseTimeMs);

            // Step 6: Build response
            return QAResponseVO.builder()
                    .question(request.getQuestion())
                    .answer(llmResponse.getAnswer())
                    .sourceDocuments(relevantDocs)
                    .model(llmResponse.getModelUsed())
                    .tokensUsed(llmResponse.getTokensUsed())
                    .responseTimeMs(responseTimeMs)
                    .build();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing QA request: {}", e.getMessage(), e);
            throw new BusinessException(500, "Failed to process question: " + e.getMessage());
        }
    }

    @Override
    public Page<QAHistory> getHistory(Long userId, int page, int size) {
        Page<QAHistory> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<QAHistory> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(QAHistory::getUserId, userId)
                .orderByDesc(QAHistory::getCreatedAt);

        return qaHistoryMapper.selectPage(pageParam, wrapper);
    }

    @Override
    public void rateQA(Long qaId, Integer rating, String feedback) {
        QAHistory history = qaHistoryMapper.selectById(qaId);

        if (history == null) {
            throw new BusinessException(404, "QA record not found");
        }

        history.setRating(rating);
        history.setFeedback(feedback);

        qaHistoryMapper.updateById(history);
    }

    /**
     * 从搜索结果构建上下文
     */
    private String buildContextFromDocs(List<VectorSearchResult> results) {
        StringBuilder context = new StringBuilder();
        context.append("Based on the following relevant documents from the knowledge base:\n\n");
        
        for (int i = 0; i < results.size(); i++) {
            VectorSearchResult result = results.get(i);
            context.append(String.format("[Document %d] (Relevance: %.2f)\n", i + 1, result.getScore()));
            context.append(result.getContent());
            context.append("\n\n");
        }
        
        return context.toString();
    }

    /**
     * Save QA history
     */
    private void saveHistory(Long userId, String question, String answer,
                             List<String> sourceDocuments, String model,
                             Integer tokensUsed, Integer responseTimeMs) {
        try {
            QAHistory history = new QAHistory();
            history.setUserId(userId);
            history.setQuestion(question);
            history.setAnswer(answer);
            history.setSourceDocuments(JSON.toJSONString(sourceDocuments));
            history.setModel(model);
            history.setTokensUsed(tokensUsed);
            history.setResponseTimeMs(responseTimeMs);
            history.setCreatedAt(LocalDateTime.now());

            qaHistoryMapper.insert(history);
            log.info("QA history saved for user: {}", userId);

        } catch (Exception e) {
            log.error("Error saving QA history: {}", e.getMessage(), e);
            // Don't throw exception - history saving failure shouldn't break the main flow
        }
    }
}
