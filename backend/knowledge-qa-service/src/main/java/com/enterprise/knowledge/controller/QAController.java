package com.enterprise.knowledge.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.domain.Result;
import com.enterprise.common.core.ratelimit.RateLimit;
import com.enterprise.common.core.ratelimit.RateLimit.LimitType;
import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.entity.QAHistory;
import com.enterprise.knowledge.domain.vo.QAHistoryVO;
import com.enterprise.knowledge.domain.vo.QAResponseVO;
import com.enterprise.knowledge.service.QAService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Question & Answer Controller
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
@Tag(name = "Q&A Service", description = "Knowledge-based Question and Answer APIs")
public class QAController {

    private final QAService qaService;

    /**
     * Ask a question
     * 限流：每用户每分钟最多 20 次提问（AI 调用成本控制）
     */
    @PostMapping("/ask")
    @Operation(summary = "Ask question", description = "Ask a question and get AI-powered answer based on knowledge base")
    @RateLimit(limit = 20, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.USER,
               message = "提问过于频繁，请稍后再试")
    public Result<QAResponseVO> ask(
            @Valid @RequestBody QARequestDTO request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Received question: question={}, model={}, userId={}", 
                request.getQuestion(), request.getModel(), userId);
        
        request.setUserId(userId != null ? userId : 1L);
        
        long startTime = System.currentTimeMillis();
        QAResponseVO response = qaService.ask(request);
        long endTime = System.currentTimeMillis();
        
        log.info("Question answered in {}ms", endTime - startTime);
        
        return Result.success(response);
    }

    /**
     * Stream ask (SSE)
     */
    @PostMapping("/ask/stream")
    @Operation(summary = "Ask question (streaming)", description = "Ask a question and receive streaming response")
    public Result<Map<String, Object>> askStream(
            @Valid @RequestBody QARequestDTO request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Received streaming question: question={}, userId={}", request.getQuestion(), userId);
        
        // TODO: Implement SSE streaming response
        // For now, return a placeholder
        Map<String, Object> result = new HashMap<>();
        result.put("message", "Streaming not implemented yet. Please use /ask endpoint.");
        result.put("streamEndpoint", "/api/qa/ask/stream/sse");
        
        return Result.success(result);
    }

    /**
     * Get QA history
     */
    @GetMapping("/history")
    @Operation(summary = "Get QA history", description = "Get question and answer history for user")
    public Result<Map<String, Object>> getHistory(
            @Parameter(description = "Page number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Getting QA history: page={}, size={}, userId={}", page, size, userId);
        
        Page<QAHistory> pageResult = qaService.getHistory(userId, page, size);
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords().stream().map(this::convertToVO).toList());
        result.put("total", pageResult.getTotal());
        result.put("page", page);
        result.put("size", size);
        result.put("pages", pageResult.getPages());
        
        return Result.success(result);
    }

    /**
     * Get QA history by ID
     */
    @GetMapping("/history/{id}")
    @Operation(summary = "Get QA detail", description = "Get detailed QA record by ID")
    public Result<QAHistoryVO> getHistoryById(
            @Parameter(description = "QA History ID") @PathVariable Long id) {
        
        log.info("Getting QA history by id: {}", id);
        
        // TODO: Implement getById in service
        return Result.error("Not implemented yet");
    }

    /**
     * Rate QA response
     */
    @PostMapping("/history/{id}/rate")
    @Operation(summary = "Rate QA response", description = "Rate the quality of QA response")
    public Result<Void> rateQA(
            @Parameter(description = "QA History ID") @PathVariable Long id,
            @Parameter(description = "Rating (1-5)") @RequestParam Integer rating,
            @Parameter(description = "Feedback") @RequestParam(required = false) String feedback) {
        
        log.info("Rating QA: id={}, rating={}, feedback={}", id, rating, feedback);
        
        if (rating < 1 || rating > 5) {
            return Result.error("Rating must be between 1 and 5");
        }
        
        qaService.rateQA(id, rating, feedback);
        return Result.success();
    }

    /**
     * Delete QA history
     */
    @DeleteMapping("/history/{id}")
    @Operation(summary = "Delete QA history", description = "Delete QA history record")
    public Result<Void> deleteHistory(
            @Parameter(description = "QA History ID") @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Deleting QA history: id={}, userId={}", id, userId);
        
        // TODO: Implement delete in service
        return Result.success();
    }

    /**
     * Clear all QA history for user
     */
    @DeleteMapping("/history")
    @Operation(summary = "Clear QA history", description = "Clear all QA history for current user")
    public Result<Void> clearHistory(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Clearing QA history for user: {}", userId);
        
        // TODO: Implement clear history in service
        return Result.success();
    }

    /**
     * Get available models
     */
    @GetMapping("/models")
    @Operation(summary = "Get available models", description = "Get list of available AI models")
    public Result<Map<String, Object>> getAvailableModels() {
        
        Map<String, Object> models = new HashMap<>();
        models.put("models", new String[]{"claude", "gpt-3.5-turbo", "gpt-4"});
        models.put("default", "claude");
        
        return Result.success(models);
    }

    /**
     * Get QA statistics
     */
    @GetMapping("/stats")
    @Operation(summary = "Get QA statistics", description = "Get QA usage statistics")
    public Result<Map<String, Object>> getStats(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Getting QA stats for user: {}", userId);
        
        // TODO: Implement actual statistics
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalQuestions", 0);
        stats.put("totalTokensUsed", 0);
        stats.put("averageResponseTime", 0);
        stats.put("averageRating", 0.0);
        stats.put("todayQuestions", 0);
        
        return Result.success(stats);
    }

    /**
     * Convert QAHistory entity to VO
     */
    private QAHistoryVO convertToVO(QAHistory history) {
        if (history == null) {
            return null;
        }
        return QAHistoryVO.builder()
                .id(history.getId())
                .userId(history.getUserId())
                .question(history.getQuestion())
                .answer(history.getAnswer())
                .sourceDocuments(history.getSourceDocuments())
                .model(history.getModel())
                .tokensUsed(history.getTokensUsed())
                .responseTimeMs(history.getResponseTimeMs())
                .rating(history.getRating())
                .feedback(history.getFeedback())
                .createdAt(history.getCreatedAt())
                .build();
    }
}
