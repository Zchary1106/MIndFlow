package com.enterprise.knowledge.agent.memory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Agent 记忆系统
 * 管理 Agent 的短期记忆和长期记忆
 * 
 * @author Enterprise AI Team
 */
public class AgentMemory {

    /**
     * 短期记忆 - 当前会话上下文
     */
    private final List<MemoryItem> shortTermMemory = Collections.synchronizedList(new ArrayList<>());
    
    /**
     * 长期记忆 - 持久化的知识
     */
    private final Map<String, MemoryItem> longTermMemory = new ConcurrentHashMap<>();
    
    /**
     * 工作记忆 - 当前任务相关信息
     */
    private final Map<String, Object> workingMemory = new ConcurrentHashMap<>();
    
    /**
     * 短期记忆容量限制
     */
    private final int shortTermCapacity;

    public AgentMemory() {
        this(100);
    }

    public AgentMemory(int shortTermCapacity) {
        this.shortTermCapacity = shortTermCapacity;
    }

    /**
     * 添加到短期记忆
     */
    public void addToShortTerm(String content, MemoryType type) {
        MemoryItem item = MemoryItem.builder()
            .id(UUID.randomUUID().toString())
            .content(content)
            .type(type)
            .timestamp(System.currentTimeMillis())
            .importance(0.5)
            .build();
        
        shortTermMemory.add(item);
        
        // 超出容量时移除旧记忆
        while (shortTermMemory.size() > shortTermCapacity) {
            shortTermMemory.remove(0);
        }
    }

    /**
     * 添加到长期记忆
     */
    public void addToLongTerm(String key, String content, MemoryType type, double importance) {
        MemoryItem item = MemoryItem.builder()
            .id(key)
            .content(content)
            .type(type)
            .timestamp(System.currentTimeMillis())
            .importance(importance)
            .accessCount(0)
            .build();
        
        longTermMemory.put(key, item);
    }

    /**
     * 从长期记忆获取
     */
    public MemoryItem getFromLongTerm(String key) {
        MemoryItem item = longTermMemory.get(key);
        if (item != null) {
            item.setAccessCount(item.getAccessCount() + 1);
            item.setLastAccessTime(System.currentTimeMillis());
        }
        return item;
    }

    /**
     * 设置工作记忆
     */
    public void setWorkingMemory(String key, Object value) {
        workingMemory.put(key, value);
    }

    /**
     * 获取工作记忆
     */
    @SuppressWarnings("unchecked")
    public <T> T getWorkingMemory(String key, Class<T> clazz) {
        Object value = workingMemory.get(key);
        if (value != null && clazz.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 获取最近的短期记忆
     */
    public List<MemoryItem> getRecentShortTermMemory(int count) {
        int size = shortTermMemory.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(shortTermMemory.subList(start, size));
    }

    /**
     * 搜索记忆 (简单关键词匹配)
     */
    public List<MemoryItem> search(String query) {
        List<MemoryItem> results = new ArrayList<>();
        String lowerQuery = query.toLowerCase();
        
        // 搜索短期记忆
        for (MemoryItem item : shortTermMemory) {
            if (item.getContent().toLowerCase().contains(lowerQuery)) {
                results.add(item);
            }
        }
        
        // 搜索长期记忆
        for (MemoryItem item : longTermMemory.values()) {
            if (item.getContent().toLowerCase().contains(lowerQuery)) {
                results.add(item);
            }
        }
        
        // 按重要性和时间排序
        results.sort((a, b) -> {
            int importanceCompare = Double.compare(b.getImportance(), a.getImportance());
            if (importanceCompare != 0) return importanceCompare;
            return Long.compare(b.getTimestamp(), a.getTimestamp());
        });
        
        return results;
    }

    /**
     * 清空短期记忆
     */
    public void clearShortTermMemory() {
        shortTermMemory.clear();
    }

    /**
     * 清空工作记忆
     */
    public void clearWorkingMemory() {
        workingMemory.clear();
    }

    /**
     * 将重要的短期记忆转移到长期记忆
     */
    public void consolidate(double importanceThreshold) {
        List<MemoryItem> toConsolidate = new ArrayList<>();
        
        for (MemoryItem item : shortTermMemory) {
            if (item.getImportance() >= importanceThreshold) {
                toConsolidate.add(item);
            }
        }
        
        for (MemoryItem item : toConsolidate) {
            longTermMemory.put(item.getId(), item);
        }
    }

    /**
     * 获取记忆统计
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("shortTermCount", shortTermMemory.size());
        stats.put("shortTermCapacity", shortTermCapacity);
        stats.put("longTermCount", longTermMemory.size());
        stats.put("workingMemoryKeys", workingMemory.keySet());
        return stats;
    }

    /**
     * 记忆项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemoryItem {
        private String id;
        private String content;
        private MemoryType type;
        private long timestamp;
        private double importance;
        private int accessCount;
        private long lastAccessTime;
        private Map<String, Object> metadata;
    }

    /**
     * 记忆类型
     */
    public enum MemoryType {
        CONVERSATION,   // 对话
        OBSERVATION,    // 观察
        THOUGHT,        // 思考
        ACTION,         // 行动
        RESULT,         // 结果
        KNOWLEDGE       // 知识
    }
}
