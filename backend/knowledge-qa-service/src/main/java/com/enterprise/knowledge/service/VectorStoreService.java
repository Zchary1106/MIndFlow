package com.enterprise.knowledge.service;

import java.util.List;

/**
 * 向量存储服务接口
 * 
 * @author Enterprise AI Team
 */
public interface VectorStoreService {

    /**
     * 初始化向量集合
     */
    void initCollection();

    /**
     * 存储文档向量
     * 
     * @param documentId 文档ID
     * @param chunkId 分块ID
     * @param content 文本内容
     * @param embedding 向量
     */
    void storeVector(Long documentId, String chunkId, String content, float[] embedding);

    /**
     * 批量存储向量
     * 
     * @param documentId 文档ID
     * @param chunks 文本分块列表
     * @param embeddings 向量列表
     */
    void storeVectorsBatch(Long documentId, List<String> chunks, List<float[]> embeddings);

    /**
     * 搜索相似文档
     * 
     * @param queryEmbedding 查询向量
     * @param topK 返回结果数
     * @return 相似文档内容列表
     */
    List<VectorSearchResult> searchSimilar(float[] queryEmbedding, int topK);

    /**
     * 搜索相似文档（支持集合名称和相似度阈值）
     * 
     * @param collectionName 集合名称
     * @param queryVector 查询向量
     * @param topK 返回结果数
     * @param similarityThreshold 相似度阈值
     * @return 搜索结果列表
     */
    List<SearchResult> searchSimilar(String collectionName, List<Float> queryVector, int topK, float similarityThreshold);

    /**
     * 删除文档的所有向量
     * 
     * @param documentId 文档ID
     */
    void deleteByDocumentId(Long documentId);

    /**
     * 获取向量数量
     * 
     * @return 向量数量
     */
    long getVectorCount();

    /**
     * 向量搜索结果
     */
    class VectorSearchResult {
        private Long documentId;
        private String chunkId;
        private String content;
        private float score;

        public VectorSearchResult() {}

        public VectorSearchResult(Long documentId, String chunkId, String content, float score) {
            this.documentId = documentId;
            this.chunkId = chunkId;
            this.content = content;
            this.score = score;
        }

        public Long getDocumentId() { return documentId; }
        public void setDocumentId(Long documentId) { this.documentId = documentId; }
        public String getChunkId() { return chunkId; }
        public void setChunkId(String chunkId) { this.chunkId = chunkId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public float getScore() { return score; }
        public void setScore(float score) { this.score = score; }
    }

    /**
     * 搜索结果（用于流式问答）
     */
    class SearchResult {
        private Long documentId;
        private String chunkId;
        private String content;
        private float score;
        private String collectionName;

        public SearchResult() {}

        public SearchResult(Long documentId, String chunkId, String content, float score) {
            this.documentId = documentId;
            this.chunkId = chunkId;
            this.content = content;
            this.score = score;
        }

        public Long getDocumentId() { return documentId; }
        public void setDocumentId(Long documentId) { this.documentId = documentId; }
        public String getChunkId() { return chunkId; }
        public void setChunkId(String chunkId) { this.chunkId = chunkId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public float getScore() { return score; }
        public void setScore(float score) { this.score = score; }
        public String getCollectionName() { return collectionName; }
        public void setCollectionName(String collectionName) { this.collectionName = collectionName; }
    }
}
