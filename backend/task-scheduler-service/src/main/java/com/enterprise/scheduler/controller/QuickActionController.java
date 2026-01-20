package com.enterprise.scheduler.controller;

import com.enterprise.scheduler.domain.dto.QuickActionDTO;
import com.enterprise.scheduler.domain.vo.ReportVO;
import com.enterprise.scheduler.service.QuickActionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Quick Action Controller
 * Provides one-click operations for common tasks
 */
@Tag(name = "快速操作", description = "一键执行常用任务")
@RestController
@RequestMapping("/api/quick-actions")
@RequiredArgsConstructor
public class QuickActionController {

    private final QuickActionService quickActionService;

    @Operation(summary = "执行快速操作")
    @PostMapping("/execute")
    public ResponseEntity<Map<String, Object>> executeAction(@RequestBody QuickActionDTO dto) {
        Map<String, Object> result = quickActionService.executeAction(dto.getActionKey(), dto.getParams());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "生成数据报告")
    @PostMapping("/report/generate")
    public ResponseEntity<ReportVO> generateReport(@RequestParam String reportType) {
        ReportVO report = quickActionService.generateReport(reportType);
        return ResponseEntity.ok(report);
    }

    @Operation(summary = "获取最新报告")
    @GetMapping("/report/latest")
    public ResponseEntity<ReportVO> getLatestReport(@RequestParam String reportType) {
        ReportVO report = quickActionService.getLatestReport(reportType);
        return ResponseEntity.ok(report);
    }

    @Operation(summary = "触发文档摘要生成")
    @PostMapping("/trigger/doc-summary")
    public ResponseEntity<Map<String, Object>> triggerDocSummary(
            @RequestParam(defaultValue = "10") int batchSize) {
        Map<String, Object> result = quickActionService.triggerDocSummary(batchSize);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "触发知识库质量检测")
    @PostMapping("/trigger/quality-check")
    public ResponseEntity<Map<String, Object>> triggerQualityCheck() {
        Map<String, Object> result = quickActionService.triggerQualityCheck();
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "刷新系统缓存")
    @PostMapping("/trigger/cache-refresh")
    public ResponseEntity<Map<String, Object>> triggerCacheRefresh(
            @RequestParam(defaultValue = "*") String keyPattern) {
        Map<String, Object> result = quickActionService.triggerCacheRefresh(keyPattern);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "触发文档向量化")
    @PostMapping("/trigger/vectorize")
    public ResponseEntity<Map<String, Object>> triggerVectorize(
            @RequestParam(defaultValue = "20") int batchSize) {
        Map<String, Object> result = quickActionService.triggerVectorize(batchSize);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "获取系统统计数据")
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        Map<String, Object> stats = quickActionService.getSystemStats();
        return ResponseEntity.ok(stats);
    }
}
