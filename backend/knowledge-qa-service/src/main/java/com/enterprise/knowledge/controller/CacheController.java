package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.R;
import com.enterprise.common.redis.service.HotDataCacheService;
import com.enterprise.common.redis.service.RedisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cache Management Controller
 * Provides endpoints for cache monitoring and management
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
@Tag(name = "Cache Management", description = "Cache monitoring and management APIs")
public class CacheController {

    private final RedisService redisService;
    private final HotDataCacheService hotDataCacheService;
    private final CacheManager cacheManager;

    /**
     * Get cache statistics
     */
    @GetMapping("/stats")
    @Operation(summary = "Get cache statistics", description = "Get cache statistics including hot data counts")
    public R<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // Hot data stats
        stats.put("hotData", hotDataCacheService.getCacheStats());
        
        // Cache names
        stats.put("cacheNames", cacheManager.getCacheNames());
        
        return R.success(stats);
    }

    /**
     * Get hot questions ranking
     */
    @GetMapping("/hot/questions")
    @Operation(summary = "Get hot questions", description = "Get top N hot questions")
    public R<List<Map<String, Object>>> getHotQuestions(
            @RequestParam(defaultValue = "10") int topN) {
        List<Map<String, Object>> ranking = hotDataCacheService.getTopRanking("questions:hot", topN);
        return R.success(ranking);
    }

    /**
     * Get hot documents ranking
     */
    @GetMapping("/hot/documents")
    @Operation(summary = "Get hot documents", description = "Get top N hot documents")
    public R<List<String>> getHotDocuments(
            @RequestParam(defaultValue = "10") int topN) {
        List<String> hotDocs = hotDataCacheService.getHotDocuments(topN);
        return R.success(hotDocs);
    }

    /**
     * Get daily active user count
     */
    @GetMapping("/stats/dau")
    @Operation(summary = "Get DAU", description = "Get daily active user count")
    public R<Long> getDailyActiveUserCount() {
        Long count = hotDataCacheService.getDailyActiveUserCount();
        return R.success(count);
    }

    /**
     * Clear specific cache
     */
    @DeleteMapping("/clear/{cacheName}")
    @Operation(summary = "Clear cache", description = "Clear a specific cache by name")
    public R<String> clearCache(@PathVariable String cacheName) {
        var cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
            log.info("Cache cleared: {}", cacheName);
            return R.success("Cache '" + cacheName + "' cleared successfully");
        }
        return R.error(404, "Cache not found: " + cacheName);
    }

    /**
     * Clear all caches
     */
    @DeleteMapping("/clear-all")
    @Operation(summary = "Clear all caches", description = "Clear all caches")
    public R<String> clearAllCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
        log.info("All caches cleared");
        return R.success("All caches cleared successfully");
    }

    /**
     * Clear hot data
     */
    @DeleteMapping("/hot/clear/{type}")
    @Operation(summary = "Clear hot data", description = "Clear hot data for a specific type")
    public R<String> clearHotData(@PathVariable String type) {
        hotDataCacheService.clearHotData(type);
        return R.success("Hot data cleared for type: " + type);
    }

    /**
     * Get cache value (for debugging)
     */
    @GetMapping("/get")
    @Operation(summary = "Get cache value", description = "Get value from cache by key (for debugging)")
    public R<Object> getCacheValue(@RequestParam String key) {
        Object value = redisService.get(key);
        return R.success(value);
    }
}
