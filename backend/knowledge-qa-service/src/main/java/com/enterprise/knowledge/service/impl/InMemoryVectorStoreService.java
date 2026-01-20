package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.VectorStoreService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 内存向量存储服务实现
 * 用于开发和测试环境，或 Milvus 不可用时的备选方案
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "milvus.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryVectorStoreService implements VectorStoreService {

    /**
     * 内存存储: chunkId -> VectorEntry
     */
    private final Map<String, VectorEntry> vectorStore = new ConcurrentHashMap<>();

    /**
     * 文档ID到分块ID的映射
     */
    private final Map<Long, Set<String>> documentChunks = new ConcurrentHashMap<>();

    @Override
    public void initCollection() {
        log.info("In-memory vector store initialized");
    }

    @Override
    public void storeVector(Long documentId, String chunkId, String content, float[] embedding) {
        VectorEntry entry = new VectorEntry(documentId, chunkId, content, embedding);
        vectorStore.put(chunkId, entry);
        
        documentChunks.computeIfAbsent(documentId, k -> ConcurrentHashMap.newKeySet())
                .add(chunkId);
        
        log.debug("Stored vector for chunk: {}", chunkId);
    }

    @Override
    public void storeVectorsBatch(Long documentId, List<String> chunks, List<float[]> embeddings) {
        if (chunks.size() != embeddings.size()) {
            throw new IllegalArgumentException("Chunks and embeddings size mismatch");
        }

        for (int i = 0; i < chunks.size(); i++) {
            String chunkId = documentId + "_" + i;
            storeVector(documentId, chunkId, chunks.get(i), embeddings.get(i));
        }
        
        log.info("Stored {} vectors for document {} in memory", chunks.size(), documentId);
    }

    @Override
    public List<VectorSearchResult> searchSimilar(float[] queryEmbedding, int topK) {
        if (vectorStore.isEmpty()) {
            log.warn("Vector store is empty, returning empty results");
            return Collections.emptyList();
        }

        // 计算所有向量的相似度
        List<ScoredEntry> scoredEntries = vectorStore.values().stream()
                .map(entry -> new ScoredEntry(entry, cosineSimilarity(queryEmbedding, entry.embedding)))
                .sorted((a, b) -> Float.compare(b.score, a.score)) // 降序
                .limit(topK)
                .collect(Collectors.toList());

        List<VectorSearchResult> results = scoredEntries.stream()
                .map(scored -> new VectorSearchResult(
                        scored.entry.documentId,
                        scored.entry.chunkId,
                        scored.entry.content,
                        scored.score
                ))
                .collect(Collectors.toList());

        log.info("Found {} similar documents from {} total vectors", results.size(), vectorStore.size());
        return results;
    }

    @Override
    public List<SearchResult> searchSimilar(String collectionName, List<Float> queryVector, int topK, float similarityThreshold) {
        if (vectorStore.isEmpty()) {
            log.warn("Vector store is empty, returning empty results");
            return Collections.emptyList();
        }

        // 转换 List<Float> 为 float[]
        float[] queryEmbedding = new float[queryVector.size()];
        for (int i = 0; i < queryVector.size(); i++) {
            queryEmbedding[i] = queryVector.get(i);
        }

        // 计算所有向量的相似度
        List<ScoredEntry> scoredEntries = vectorStore.values().stream()
                .map(entry -> new ScoredEntry(entry, cosineSimilarity(queryEmbedding, entry.embedding)))
                .filter(scored -> scored.score >= similarityThreshold)
                .sorted((a, b) -> Float.compare(b.score, a.score)) // 降序
                .limit(topK)
                .collect(Collectors.toList());

        List<SearchResult> results = scoredEntries.stream()
                .map(scored -> {
                    SearchResult result = new SearchResult(
                            scored.entry.documentId,
                            scored.entry.chunkId,
                            scored.entry.content,
                            scored.score
                    );
                    result.setCollectionName(collectionName);
                    return result;
                })
                .collect(Collectors.toList());

        log.info("Found {} similar documents with threshold {} from {} total vectors", 
                results.size(), similarityThreshold, vectorStore.size());
        return results;
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        Set<String> chunks = documentChunks.remove(documentId);
        if (chunks != null) {
            chunks.forEach(vectorStore::remove);
            log.info("Deleted {} vectors for document {}", chunks.size(), documentId);
        }
    }

    @Override
    public long getVectorCount() {
        return vectorStore.size();
    }

    /**
     * 计算余弦相似度
     */
    private float cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Vectors must have same dimension");
        }

        float dotProduct = 0;
        float normA = 0;
        float normB = 0;

        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0 || normB == 0) {
            return 0;
        }

        return (float) (dotProduct / (Math.sqrt(normA) * Math.sqrt(normB)));
    }

    /**
     * 向量条目
     */
    private static class VectorEntry {
        final Long documentId;
        final String chunkId;
        final String content;
        final float[] embedding;

        VectorEntry(Long documentId, String chunkId, String content, float[] embedding) {
            this.documentId = documentId;
            this.chunkId = chunkId;
            this.content = content;
            this.embedding = embedding;
        }
    }

    /**
     * 带分数的条目
     */
    private static class ScoredEntry {
        final VectorEntry entry;
        final float score;

        ScoredEntry(VectorEntry entry, float score) {
            this.entry = entry;
            this.score = score;
        }
    }
}
