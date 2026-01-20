package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.common.security.annotation.RequireRole;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.utils.SecurityUtils;
import com.enterprise.knowledge.service.ApiStatsService;
import com.enterprise.knowledge.service.ApiStatsService.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API 统计控制器
 *
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
@Tag(name = "API Stats", description = "API 调用统计接口")
public class ApiStatsController {

    private final ApiStatsService apiStatsService;

    @GetMapping("/today")
    @Operation(summary = "获取今日统计", description = "获取今日 API 调用统计数据")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<ApiStats> getTodayStats() {
        ApiStats stats = apiStatsService.getTodayStats();
        return Result.success(stats);
    }

    @GetMapping("/range")
    @Operation(summary = "获取日期范围统计", description = "获取指定日期范围内的统计数据")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<List<DailyStats>> getStatsInRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<DailyStats> stats = apiStatsService.getStatsInRange(startDate, endDate);
        return Result.success(stats);
    }

    @GetMapping("/top-endpoints")
    @Operation(summary = "获取热门接口", description = "获取调用次数最多的接口")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<List<EndpointStats>> getTopEndpoints(
            @RequestParam(defaultValue = "10") int topN) {
        List<EndpointStats> stats = apiStatsService.getTopEndpoints(topN);
        return Result.success(stats);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "获取用户统计", description = "获取指定用户的 API 调用统计")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<UserApiStats> getUserStats(@PathVariable Long userId) {
        UserApiStats stats = apiStatsService.getUserStats(userId);
        return Result.success(stats);
    }

    @GetMapping("/my")
    @Operation(summary = "获取我的统计", description = "获取当前用户的 API 调用统计")
    @RequiresAuthentication
    public Result<UserApiStats> getMyStats() {
        Long userId = SecurityUtils.getCurrentUserId();
        UserApiStats stats = apiStatsService.getUserStats(userId);
        return Result.success(stats);
    }

    @GetMapping("/errors")
    @Operation(summary = "获取错误统计", description = "获取今日错误码分布统计")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<Map<Integer, Long>> getErrorStats() {
        Map<Integer, Long> errors = apiStatsService.getErrorStats();
        return Result.success(errors);
    }

    @GetMapping("/qps")
    @Operation(summary = "获取实时 QPS", description = "获取当前每秒请求数")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<Map<String, Object>> getCurrentQps() {
        double qps = apiStatsService.getCurrentQps();
        Map<String, Object> result = new HashMap<>();
        result.put("qps", qps);
        result.put("timestamp", System.currentTimeMillis());
        return Result.success(result);
    }

    @GetMapping("/dashboard")
    @Operation(summary = "获取统计仪表盘数据", description = "获取仪表盘展示所需的综合统计数据")
    @RequiresAuthentication
    @RequireRole("ADMIN")
    public Result<Map<String, Object>> getDashboardStats() {
        Map<String, Object> dashboard = new HashMap<>();
        
        // 今日统计
        dashboard.put("today", apiStatsService.getTodayStats());
        
        // 最近7天趋势
        LocalDate today = LocalDate.now();
        dashboard.put("weeklyTrend", apiStatsService.getStatsInRange(today.minusDays(6), today));
        
        // 热门接口 Top 5
        dashboard.put("topEndpoints", apiStatsService.getTopEndpoints(5));
        
        // 错误分布
        dashboard.put("errors", apiStatsService.getErrorStats());
        
        // 实时 QPS
        dashboard.put("qps", apiStatsService.getCurrentQps());
        
        return Result.success(dashboard);
    }
}
