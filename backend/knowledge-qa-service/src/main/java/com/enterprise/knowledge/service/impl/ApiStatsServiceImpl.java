package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.ApiStatsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * API 统计服务实现
 * 使用 Redis 进行高性能计数和统计
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiStatsServiceImpl implements ApiStatsService {

    private final StringRedisTemplate redisTemplate;

    private static final String STATS_PREFIX = "api:stats:";
    private static final String DAILY_PREFIX = STATS_PREFIX + "daily:";
    private static final String ENDPOINT_PREFIX = STATS_PREFIX + "endpoint:";
    private static final String USER_PREFIX = STATS_PREFIX + "user:";
    private static final String ERROR_PREFIX = STATS_PREFIX + "error:";
    private static final String QPS_KEY = STATS_PREFIX + "qps";
    private static final String RESPONSE_TIME_KEY = STATS_PREFIX + "response_time:";

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    // QPS 计算用
    private final AtomicLong requestCount = new AtomicLong(0);
    private volatile double currentQps = 0.0;

    @Override
    public void recordApiCall(String endpoint, String method, Long userId, long responseTime, int statusCode) {
        String today = LocalDate.now().format(DATE_FORMATTER);
        
        try {
            // 1. 增加总调用次数
            String dailyKey = DAILY_PREFIX + today;
            redisTemplate.opsForHash().increment(dailyKey, "total", 1);
            redisTemplate.expire(dailyKey, 90, TimeUnit.DAYS);

            // 2. 记录成功/失败
            if (statusCode >= 200 && statusCode < 400) {
                redisTemplate.opsForHash().increment(dailyKey, "success", 1);
            } else {
                redisTemplate.opsForHash().increment(dailyKey, "error", 1);
                // 记录错误码统计
                String errorKey = ERROR_PREFIX + today;
                redisTemplate.opsForHash().increment(errorKey, String.valueOf(statusCode), 1);
                redisTemplate.expire(errorKey, 30, TimeUnit.DAYS);
            }

            // 3. 记录响应时间
            String rtKey = RESPONSE_TIME_KEY + today;
            redisTemplate.opsForList().rightPush(rtKey, String.valueOf(responseTime));
            // 只保留最近 10000 条
            redisTemplate.opsForList().trim(rtKey, -10000, -1);
            redisTemplate.expire(rtKey, 7, TimeUnit.DAYS);

            // 4. 记录接口统计
            String endpointKey = ENDPOINT_PREFIX + today + ":" + method + ":" + endpoint.hashCode();
            redisTemplate.opsForHash().increment(endpointKey, "count", 1);
            redisTemplate.opsForHash().put(endpointKey, "endpoint", endpoint);
            redisTemplate.opsForHash().put(endpointKey, "method", method);
            
            // 累加响应时间用于计算平均值
            redisTemplate.opsForHash().increment(endpointKey, "totalTime", responseTime);
            if (statusCode >= 400) {
                redisTemplate.opsForHash().increment(endpointKey, "errors", 1);
            }
            redisTemplate.expire(endpointKey, 30, TimeUnit.DAYS);

            // 5. 记录用户统计
            if (userId != null) {
                String userKey = USER_PREFIX + userId;
                redisTemplate.opsForHash().increment(userKey, "total", 1);
                redisTemplate.opsForHash().increment(userKey, "day:" + today, 1);
                redisTemplate.opsForHash().put(userKey, "lastCall", today);
                
                // 设置首次调用日期
                if (!redisTemplate.opsForHash().hasKey(userKey, "firstCall")) {
                    redisTemplate.opsForHash().put(userKey, "firstCall", today);
                }
                redisTemplate.expire(userKey, 365, TimeUnit.DAYS);

                // 记录独立用户
                redisTemplate.opsForSet().add(DAILY_PREFIX + today + ":users", String.valueOf(userId));
            }

            // 6. QPS 计数
            requestCount.incrementAndGet();

        } catch (Exception e) {
            log.error("Failed to record API stats", e);
        }
    }

    @Override
    public ApiStats getTodayStats() {
        String today = LocalDate.now().format(DATE_FORMATTER);
        String dailyKey = DAILY_PREFIX + today;
        String rtKey = RESPONSE_TIME_KEY + today;
        String usersKey = DAILY_PREFIX + today + ":users";

        Map<Object, Object> stats = redisTemplate.opsForHash().entries(dailyKey);
        
        long totalCalls = parseLong(stats.get("total"));
        long successCalls = parseLong(stats.get("success"));
        long errorCalls = parseLong(stats.get("error"));

        // 计算响应时间统计
        List<String> responseTimes = redisTemplate.opsForList().range(rtKey, 0, -1);
        double avgResponseTime = 0;
        double maxResponseTime = 0;
        double minResponseTime = Double.MAX_VALUE;

        if (responseTimes != null && !responseTimes.isEmpty()) {
            List<Long> times = responseTimes.stream()
                    .map(Long::parseLong)
                    .collect(Collectors.toList());
            
            avgResponseTime = times.stream().mapToLong(Long::longValue).average().orElse(0);
            maxResponseTime = times.stream().mapToLong(Long::longValue).max().orElse(0);
            minResponseTime = times.stream().mapToLong(Long::longValue).min().orElse(0);
        }

        Long uniqueUsers = redisTemplate.opsForSet().size(usersKey);

        return new ApiStats(
                totalCalls,
                successCalls,
                errorCalls,
                avgResponseTime,
                maxResponseTime,
                minResponseTime == Double.MAX_VALUE ? 0 : minResponseTime,
                uniqueUsers != null ? uniqueUsers : 0
        );
    }

    @Override
    public List<DailyStats> getStatsInRange(LocalDate startDate, LocalDate endDate) {
        List<DailyStats> result = new ArrayList<>();
        
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            String dateStr = current.format(DATE_FORMATTER);
            String dailyKey = DAILY_PREFIX + dateStr;
            
            Map<Object, Object> stats = redisTemplate.opsForHash().entries(dailyKey);
            
            if (!stats.isEmpty()) {
                long totalCalls = parseLong(stats.get("total"));
                long successCalls = parseLong(stats.get("success"));
                
                // 简化版：不计算每日平均响应时间
                result.add(new DailyStats(current, totalCalls, successCalls, 0));
            }
            
            current = current.plusDays(1);
        }
        
        return result;
    }

    @Override
    public List<EndpointStats> getTopEndpoints(int topN) {
        String today = LocalDate.now().format(DATE_FORMATTER);
        String pattern = ENDPOINT_PREFIX + today + ":*";
        
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys == null || keys.isEmpty()) {
            return List.of();
        }

        List<EndpointStats> allStats = new ArrayList<>();
        
        for (String key : keys) {
            Map<Object, Object> data = redisTemplate.opsForHash().entries(key);
            if (data.isEmpty()) continue;

            String endpoint = (String) data.get("endpoint");
            String method = (String) data.get("method");
            long count = parseLong(data.get("count"));
            long totalTime = parseLong(data.get("totalTime"));
            long errors = parseLong(data.get("errors"));
            
            double avgTime = count > 0 ? (double) totalTime / count : 0;
            
            allStats.add(new EndpointStats(endpoint, method, count, avgTime, errors));
        }

        return allStats.stream()
                .sorted((a, b) -> Long.compare(b.callCount(), a.callCount()))
                .limit(topN)
                .collect(Collectors.toList());
    }

    @Override
    public UserApiStats getUserStats(Long userId) {
        String userKey = USER_PREFIX + userId;
        Map<Object, Object> data = redisTemplate.opsForHash().entries(userKey);
        
        if (data.isEmpty()) {
            return new UserApiStats(userId, 0, 0, null, null);
        }

        String today = LocalDate.now().format(DATE_FORMATTER);
        long totalCalls = parseLong(data.get("total"));
        long todayCalls = parseLong(data.get("day:" + today));
        
        String firstCallStr = (String) data.get("firstCall");
        String lastCallStr = (String) data.get("lastCall");
        
        LocalDate firstCall = firstCallStr != null ? LocalDate.parse(firstCallStr, DATE_FORMATTER) : null;
        LocalDate lastCall = lastCallStr != null ? LocalDate.parse(lastCallStr, DATE_FORMATTER) : null;

        return new UserApiStats(userId, totalCalls, todayCalls, firstCall, lastCall);
    }

    @Override
    public Map<Integer, Long> getErrorStats() {
        String today = LocalDate.now().format(DATE_FORMATTER);
        String errorKey = ERROR_PREFIX + today;
        
        Map<Object, Object> errors = redisTemplate.opsForHash().entries(errorKey);
        
        return errors.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> Integer.parseInt((String) e.getKey()),
                        e -> parseLong(e.getValue())
                ));
    }

    @Override
    public double getCurrentQps() {
        return currentQps;
    }

    /**
     * 每秒计算 QPS
     */
    @Scheduled(fixedRate = 1000)
    public void calculateQps() {
        long count = requestCount.getAndSet(0);
        currentQps = count;
        
        // 存储到 Redis 供其他实例查看
        redisTemplate.opsForValue().set(QPS_KEY, String.valueOf(currentQps), 5, TimeUnit.SECONDS);
    }

    /**
     * 解析 Long 值
     */
    private long parseLong(Object value) {
        if (value == null) return 0;
        if (value instanceof Long) return (Long) value;
        if (value instanceof Integer) return ((Integer) value).longValue();
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }
}
