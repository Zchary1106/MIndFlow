package com.enterprise.scheduler.job;

import com.enterprise.scheduler.domain.entity.Task;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobDataMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Data Sync Job
 * Performs data synchronization and cache operations
 */
@Slf4j
@Component
public class DataSyncJob extends BaseJob {

    @Autowired
    private StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected String doExecute(Task task, JobDataMap dataMap) throws Exception {
        String config = task.getConfig();
        if (config == null || config.isEmpty()) {
            throw new IllegalArgumentException("Task config is required for data sync job");
        }

        JsonNode configNode = objectMapper.readTree(config);
        String syncType = getRequiredField(configNode, "syncType");

        switch (syncType.toUpperCase()) {
            case "CACHE_REFRESH":
                return executeCacheRefresh(configNode);
            case "CACHE_CLEAR":
                return executeCacheClear(configNode);
            case "CACHE_WARM":
                return executeCacheWarm(configNode);
            default:
                throw new IllegalArgumentException("Unknown sync type: " + syncType);
        }
    }

    private String executeCacheRefresh(JsonNode config) {
        String keyPattern = config.has("keyPattern") ? config.get("keyPattern").asText() : "*";
        log.info("Refreshing cache with pattern: {}", keyPattern);

        // Get keys matching pattern and refresh them
        var keys = redisTemplate.keys(keyPattern);
        int refreshed = 0;

        if (keys != null) {
            for (String key : keys) {
                // Get TTL and reset if needed
                Long ttl = redisTemplate.getExpire(key);
                if (ttl != null && ttl > 0) {
                    String value = redisTemplate.opsForValue().get(key);
                    if (value != null) {
                        redisTemplate.opsForValue().set(key, value, ttl, TimeUnit.SECONDS);
                        refreshed++;
                    }
                }
            }
        }

        return String.format("Cache refresh completed. Keys refreshed: %d", refreshed);
    }

    private String executeCacheClear(JsonNode config) {
        String keyPattern = getRequiredField(config, "keyPattern");
        log.info("Clearing cache with pattern: {}", keyPattern);

        var keys = redisTemplate.keys(keyPattern);
        int deleted = 0;

        if (keys != null && !keys.isEmpty()) {
            deleted = keys.size();
            redisTemplate.delete(keys);
        }

        return String.format("Cache clear completed. Keys deleted: %d", deleted);
    }

    private String executeCacheWarm(JsonNode config) {
        log.info("Executing cache warm-up");

        // This is a placeholder for cache warming logic
        // In real implementation, this would fetch data from database and populate cache
        int warmed = 0;

        if (config.has("keys")) {
            JsonNode keysNode = config.get("keys");
            for (JsonNode keyConfig : keysNode) {
                String key = keyConfig.get("key").asText();
                String value = keyConfig.get("value").asText();
                int ttl = keyConfig.has("ttl") ? keyConfig.get("ttl").asInt() : 3600;

                redisTemplate.opsForValue().set(key, value, ttl, TimeUnit.SECONDS);
                warmed++;
            }
        }

        return String.format("Cache warm-up completed. Keys warmed: %d", warmed);
    }

    private String getRequiredField(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) {
            throw new IllegalArgumentException("Required field missing: " + field);
        }
        return node.get(field).asText();
    }
}
