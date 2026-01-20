package com.enterprise.common.redis.service;

import com.enterprise.common.redis.constant.CacheConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Hot Data Cache Service
 * Provides ranking, counting, and hot data management functionalities
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HotDataCacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    // ==================== Ranking Operations (ZSet) ====================

    /**
     * Increment score in ranking (for counting views, likes, etc.)
     * 
     * @param rankingKey The ranking key (e.g., "qa:hot:questions")
     * @param member The member to increment
     * @param delta The value to add to the score
     * @return The new score
     */
    public Double incrementRankingScore(String rankingKey, String member, double delta) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        Double score = redisTemplate.opsForZSet().incrementScore(key, member, delta);
        log.debug("Incremented ranking score: key={}, member={}, delta={}, newScore={}", 
                key, member, delta, score);
        return score;
    }

    /**
     * Record a view/access for hot data tracking
     * 
     * @param type Type of data (e.g., "question", "document")
     * @param id The ID of the item
     */
    public void recordAccess(String type, String id) {
        String key = CacheConstants.KEY_HOT + type + ":daily";
        redisTemplate.opsForZSet().incrementScore(key, id, 1);
        
        // Set expiration for daily hot data (24 hours)
        redisTemplate.expire(key, CacheConstants.TTL_ONE_DAY, TimeUnit.SECONDS);
    }

    /**
     * Get top N hot items
     * 
     * @param rankingKey The ranking key
     * @param topN Number of top items to retrieve
     * @return List of member-score pairs, sorted by score descending
     */
    public List<Map<String, Object>> getTopRanking(String rankingKey, int topN) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        Set<ZSetOperations.TypedTuple<Object>> tuples = 
                redisTemplate.opsForZSet().reverseRangeWithScores(key, 0, topN - 1);
        
        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }

        return tuples.stream()
                .map(tuple -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("member", tuple.getValue());
                    item.put("score", tuple.getScore());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get rank of a specific member
     * 
     * @param rankingKey The ranking key
     * @param member The member to query
     * @return The rank (0-based, null if not found)
     */
    public Long getRank(String rankingKey, String member) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        return redisTemplate.opsForZSet().reverseRank(key, member);
    }

    /**
     * Get score of a specific member
     * 
     * @param rankingKey The ranking key
     * @param member The member to query
     * @return The score (null if not found)
     */
    public Double getScore(String rankingKey, String member) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        return redisTemplate.opsForZSet().score(key, member);
    }

    /**
     * Remove member from ranking
     */
    public void removeFromRanking(String rankingKey, String... members) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        redisTemplate.opsForZSet().remove(key, (Object[]) members);
    }

    /**
     * Clear old ranking data (keep only top N)
     */
    public void trimRanking(String rankingKey, int keepTopN) {
        String key = CacheConstants.KEY_RANKING + rankingKey;
        Long size = redisTemplate.opsForZSet().size(key);
        if (size != null && size > keepTopN) {
            redisTemplate.opsForZSet().removeRange(key, 0, size - keepTopN - 1);
        }
    }

    // ==================== Counter Operations ====================

    /**
     * Increment counter
     * 
     * @param counterKey The counter key
     * @return The new counter value
     */
    public Long incrementCounter(String counterKey) {
        String key = CacheConstants.KEY_COUNTER + counterKey;
        return redisTemplate.opsForValue().increment(key);
    }

    /**
     * Increment counter with expiration
     */
    public Long incrementCounter(String counterKey, long expireSeconds) {
        String key = CacheConstants.KEY_COUNTER + counterKey;
        Long value = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, expireSeconds, TimeUnit.SECONDS);
        return value;
    }

    /**
     * Get counter value
     */
    public Long getCounter(String counterKey) {
        String key = CacheConstants.KEY_COUNTER + counterKey;
        Object value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value.toString()) : 0L;
    }

    /**
     * Reset counter
     */
    public void resetCounter(String counterKey) {
        String key = CacheConstants.KEY_COUNTER + counterKey;
        redisTemplate.delete(key);
    }

    // ==================== Daily Statistics ====================

    /**
     * Get today's key for daily statistics
     */
    private String getTodayKey(String prefix) {
        String date = java.time.LocalDate.now().toString();
        return prefix + ":" + date;
    }

    /**
     * Record daily active user
     */
    public void recordDailyActiveUser(Long userId) {
        String key = CacheConstants.KEY_COUNTER + getTodayKey("dau");
        redisTemplate.opsForSet().add(key, userId.toString());
        redisTemplate.expire(key, CacheConstants.TTL_ONE_DAY * 2, TimeUnit.SECONDS);
    }

    /**
     * Get daily active user count
     */
    public Long getDailyActiveUserCount() {
        String key = CacheConstants.KEY_COUNTER + getTodayKey("dau");
        return redisTemplate.opsForSet().size(key);
    }

    /**
     * Record daily API call count
     */
    public Long recordDailyApiCall(String apiName) {
        String key = CacheConstants.KEY_COUNTER + getTodayKey("api:" + apiName);
        Long count = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, CacheConstants.TTL_ONE_DAY * 2, TimeUnit.SECONDS);
        return count;
    }

    // ==================== Hot Questions ====================

    /**
     * Record question access for hot questions tracking
     */
    public void recordQuestionAccess(Long questionId) {
        recordAccess("question", questionId.toString());
    }

    /**
     * Get hot questions
     */
    public List<String> getHotQuestions(int topN) {
        String key = CacheConstants.KEY_HOT + "question:daily";
        Set<Object> members = redisTemplate.opsForZSet().reverseRange(key, 0, topN - 1);
        if (members == null) {
            return Collections.emptyList();
        }
        return members.stream().map(Object::toString).collect(Collectors.toList());
    }

    // ==================== Hot Documents ====================

    /**
     * Record document access for hot documents tracking
     */
    public void recordDocumentAccess(Long documentId) {
        recordAccess("document", documentId.toString());
    }

    /**
     * Get hot documents
     */
    public List<String> getHotDocuments(int topN) {
        String key = CacheConstants.KEY_HOT + "document:daily";
        Set<Object> members = redisTemplate.opsForZSet().reverseRange(key, 0, topN - 1);
        if (members == null) {
            return Collections.emptyList();
        }
        return members.stream().map(Object::toString).collect(Collectors.toList());
    }

    // ==================== Cache Utilities ====================

    /**
     * Clear all hot data for a specific type
     */
    public void clearHotData(String type) {
        String pattern = CacheConstants.KEY_HOT + type + "*";
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.info("Cleared {} hot data keys for type: {}", keys.size(), type);
        }
    }

    /**
     * Get cache statistics
     */
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // DAU
        stats.put("dailyActiveUsers", getDailyActiveUserCount());
        
        // Hot questions count
        String hotQuestionsKey = CacheConstants.KEY_HOT + "question:daily";
        stats.put("trackedQuestions", redisTemplate.opsForZSet().size(hotQuestionsKey));
        
        // Hot documents count
        String hotDocumentsKey = CacheConstants.KEY_HOT + "document:daily";
        stats.put("trackedDocuments", redisTemplate.opsForZSet().size(hotDocumentsKey));
        
        return stats;
    }
}
