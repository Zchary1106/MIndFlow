package com.enterprise.knowledge.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * API 统计服务接口
 *
 * @author Enterprise AI Team
 */
public interface ApiStatsService {

    /**
     * 记录 API 调用
     *
     * @param endpoint 接口路径
     * @param method HTTP 方法
     * @param userId 用户ID
     * @param responseTime 响应时间(ms)
     * @param statusCode HTTP 状态码
     */
    void recordApiCall(String endpoint, String method, Long userId, long responseTime, int statusCode);

    /**
     * 获取今日 API 调用统计
     *
     * @return 统计数据
     */
    ApiStats getTodayStats();

    /**
     * 获取指定日期范围的统计
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计数据列表
     */
    List<DailyStats> getStatsInRange(LocalDate startDate, LocalDate endDate);

    /**
     * 获取热门接口排行
     *
     * @param topN 前 N 个
     * @return 接口调用排行
     */
    List<EndpointStats> getTopEndpoints(int topN);

    /**
     * 获取用户调用统计
     *
     * @param userId 用户ID
     * @return 用户统计数据
     */
    UserApiStats getUserStats(Long userId);

    /**
     * 获取错误统计
     *
     * @return 错误统计
     */
    Map<Integer, Long> getErrorStats();

    /**
     * 获取实时 QPS
     *
     * @return 每秒请求数
     */
    double getCurrentQps();

    /**
     * API 统计数据
     */
    record ApiStats(
            long totalCalls,
            long successCalls,
            long errorCalls,
            double avgResponseTime,
            double maxResponseTime,
            double minResponseTime,
            long uniqueUsers
    ) {}

    /**
     * 每日统计
     */
    record DailyStats(
            LocalDate date,
            long totalCalls,
            long successCalls,
            double avgResponseTime
    ) {}

    /**
     * 接口统计
     */
    record EndpointStats(
            String endpoint,
            String method,
            long callCount,
            double avgResponseTime,
            long errorCount
    ) {}

    /**
     * 用户 API 统计
     */
    record UserApiStats(
            Long userId,
            long totalCalls,
            long todayCalls,
            LocalDate firstCallDate,
            LocalDate lastCallDate
    ) {}
}
