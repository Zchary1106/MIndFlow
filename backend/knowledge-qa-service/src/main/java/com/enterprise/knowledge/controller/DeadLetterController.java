package com.enterprise.knowledge.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.domain.R;
import com.enterprise.knowledge.domain.entity.DeadLetterRecord;
import com.enterprise.knowledge.service.DeadLetterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dead Letter Controller
 * Provides endpoints for managing dead letter messages
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/dead-letter")
@RequiredArgsConstructor
@Tag(name = "Dead Letter Management", description = "APIs for managing failed messages")
public class DeadLetterController {

    private final DeadLetterService deadLetterService;

    /**
     * Get dead letter statistics
     */
    @GetMapping("/stats")
    @Operation(summary = "Get dead letter statistics")
    public R<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("pendingCount", deadLetterService.countPending());
        return R.success(stats);
    }

    /**
     * List all pending dead letters
     */
    @GetMapping("/pending")
    @Operation(summary = "List pending dead letters", description = "Get all pending dead letter messages")
    public R<List<DeadLetterRecord>> listPending() {
        return R.success(deadLetterService.getPendingDeadLetters());
    }

    /**
     * List pending dead letters with pagination
     */
    @GetMapping("/pending/page")
    @Operation(summary = "List pending dead letters with pagination")
    public R<Page<DeadLetterRecord>> listPendingPaged(
            @Parameter(description = "Page number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size) {
        return R.success(deadLetterService.getPendingDeadLetters(page, size));
    }

    /**
     * Get dead letter by ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get dead letter by ID")
    public R<DeadLetterRecord> getById(@PathVariable Long id) {
        DeadLetterRecord record = deadLetterService.getById(id);
        if (record == null) {
            return R.error("Dead letter not found");
        }
        return R.success(record);
    }

    /**
     * Retry a dead letter message
     */
    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry dead letter", description = "Resend the message to original queue")
    public R<String> retry(
            @PathVariable Long id,
            @Parameter(description = "Operator name") @RequestParam(defaultValue = "admin") String operator) {
        
        boolean success = deadLetterService.retryDeadLetter(id, operator);
        if (success) {
            return R.success("Message retried successfully");
        }
        return R.error("Failed to retry message");
    }

    /**
     * Ignore a dead letter message
     */
    @PostMapping("/{id}/ignore")
    @Operation(summary = "Ignore dead letter", description = "Mark as ignored and skip processing")
    public R<String> ignore(
            @PathVariable Long id,
            @Parameter(description = "Operator name") @RequestParam(defaultValue = "admin") String operator,
            @Parameter(description = "Reason for ignoring") @RequestParam String reason) {
        
        boolean success = deadLetterService.ignoreDeadLetter(id, operator, reason);
        if (success) {
            return R.success("Message ignored successfully");
        }
        return R.error("Failed to ignore message");
    }

    /**
     * Resolve a dead letter message
     */
    @PostMapping("/{id}/resolve")
    @Operation(summary = "Resolve dead letter", description = "Mark as resolved after manual handling")
    public R<String> resolve(
            @PathVariable Long id,
            @Parameter(description = "Operator name") @RequestParam(defaultValue = "admin") String operator,
            @Parameter(description = "Resolution notes") @RequestParam String resolution) {
        
        boolean success = deadLetterService.resolveDeadLetter(id, operator, resolution);
        if (success) {
            return R.success("Message resolved successfully");
        }
        return R.error("Failed to resolve message");
    }

    /**
     * Batch retry all pending dead letters for a queue
     */
    @PostMapping("/batch-retry")
    @Operation(summary = "Batch retry", description = "Retry all pending dead letters for a specific queue")
    public R<Map<String, Object>> batchRetry(
            @Parameter(description = "Original queue name") @RequestParam String queue,
            @Parameter(description = "Operator name") @RequestParam(defaultValue = "admin") String operator) {
        
        int successCount = deadLetterService.batchRetry(queue, operator);
        
        Map<String, Object> result = new HashMap<>();
        result.put("queue", queue);
        result.put("retriedCount", successCount);
        
        return R.success(result);
    }
}
