package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.config.MilvusConfig;
import com.enterprise.knowledge.service.VectorStoreService;
import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.*;
import io.milvus.param.*;
import io.milvus.param.collection.*;
import io.milvus.param.dml.*;
import io.milvus.param.index.*;
import io.milvus.response.QueryResultsWrapper;
import io.milvus.response.SearchResultsWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;

/**
 * Milvus 向量存储服务实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "milvus.enabled", havingValue = "true")
public class MilvusVectorStoreService implements VectorStoreService {

    private final MilvusServiceClient milvusClient;
    private final MilvusConfig milvusConfig;

    private static final String FIELD_ID = "id";
    private static final String FIELD_DOCUMENT_ID = "document_id";
    private static final String FIELD_CHUNK_ID = "chunk_id";
    private static final String FIELD_CONTENT = "content";
    private static final String FIELD_EMBEDDING = "embedding";

    @PostConstruct
    public void init() {
        initCollection();
    }

    @Override
    public void initCollection() {
        String collectionName = milvusConfig.getCollectionName();
        
        // 检查集合是否存在
        R<Boolean> hasCollection = milvusClient.hasCollection(
                HasCollectionParam.newBuilder()
                        .withCollectionName(collectionName)
                        .build()
        );

        if (hasCollection.getData()) {
            log.info("Collection {} already exists", collectionName);
            // 加载集合到内存
            loadCollection();
            return;
        }

        // 创建字段
        List<FieldType> fieldTypes = Arrays.asList(
                FieldType.newBuilder()
                        .withName(FIELD_ID)
                        .withDataType(DataType.Int64)
                        .withPrimaryKey(true)
                        .withAutoID(true)
                        .build(),
                FieldType.newBuilder()
                        .withName(FIELD_DOCUMENT_ID)
                        .withDataType(DataType.Int64)
                        .build(),
                FieldType.newBuilder()
                        .withName(FIELD_CHUNK_ID)
                        .withDataType(DataType.VarChar)
                        .withMaxLength(100)
                        .build(),
                FieldType.newBuilder()
                        .withName(FIELD_CONTENT)
                        .withDataType(DataType.VarChar)
                        .withMaxLength(65535)
                        .build(),
                FieldType.newBuilder()
                        .withName(FIELD_EMBEDDING)
                        .withDataType(DataType.FloatVector)
                        .withDimension(milvusConfig.getDimension())
                        .build()
        );

        // 创建集合
        CreateCollectionParam createCollectionParam = CreateCollectionParam.newBuilder()
                .withCollectionName(collectionName)
                .withDescription("Document vectors for RAG")
                .withFieldTypes(fieldTypes)
                .build();

        R<RpcStatus> createResult = milvusClient.createCollection(createCollectionParam);
        if (createResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to create collection: {}", createResult.getMessage());
            return;
        }
        log.info("Created collection: {}", collectionName);

        // 创建索引
        createIndex();
        
        // 加载集合
        loadCollection();
    }

    private void createIndex() {
        String collectionName = milvusConfig.getCollectionName();
        
        CreateIndexParam indexParam = CreateIndexParam.newBuilder()
                .withCollectionName(collectionName)
                .withFieldName(FIELD_EMBEDDING)
                .withIndexType(IndexType.valueOf(milvusConfig.getIndexType()))
                .withMetricType(MetricType.valueOf(milvusConfig.getMetricType()))
                .withExtraParam("{\"nlist\":1024}")
                .build();

        R<RpcStatus> createIndexResult = milvusClient.createIndex(indexParam);
        if (createIndexResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to create index: {}", createIndexResult.getMessage());
        } else {
            log.info("Created index on {}", FIELD_EMBEDDING);
        }
    }

    private void loadCollection() {
        String collectionName = milvusConfig.getCollectionName();
        
        R<RpcStatus> loadResult = milvusClient.loadCollection(
                LoadCollectionParam.newBuilder()
                        .withCollectionName(collectionName)
                        .build()
        );
        
        if (loadResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to load collection: {}", loadResult.getMessage());
        } else {
            log.info("Loaded collection: {}", collectionName);
        }
    }

    @Override
    public void storeVector(Long documentId, String chunkId, String content, float[] embedding) {
        storeVectorsBatch(documentId, List.of(content), List.of(embedding));
    }

    @Override
    public void storeVectorsBatch(Long documentId, List<String> chunks, List<float[]> embeddings) {
        if (chunks.size() != embeddings.size()) {
            throw new IllegalArgumentException("Chunks and embeddings size mismatch");
        }

        String collectionName = milvusConfig.getCollectionName();
        
        List<Long> documentIds = new ArrayList<>();
        List<String> chunkIds = new ArrayList<>();
        List<String> contents = new ArrayList<>();
        List<List<Float>> vectors = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {
            documentIds.add(documentId);
            chunkIds.add(documentId + "_" + i);
            contents.add(truncateContent(chunks.get(i)));
            vectors.add(toFloatList(embeddings.get(i)));
        }

        List<InsertParam.Field> fields = Arrays.asList(
                new InsertParam.Field(FIELD_DOCUMENT_ID, documentIds),
                new InsertParam.Field(FIELD_CHUNK_ID, chunkIds),
                new InsertParam.Field(FIELD_CONTENT, contents),
                new InsertParam.Field(FIELD_EMBEDDING, vectors)
        );

        InsertParam insertParam = InsertParam.newBuilder()
                .withCollectionName(collectionName)
                .withFields(fields)
                .build();

        R<MutationResult> insertResult = milvusClient.insert(insertParam);
        if (insertResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to insert vectors: {}", insertResult.getMessage());
            throw new RuntimeException("Failed to store vectors: " + insertResult.getMessage());
        }

        log.info("Stored {} vectors for document {}", chunks.size(), documentId);
    }

    @Override
    public List<VectorSearchResult> searchSimilar(float[] queryEmbedding, int topK) {
        String collectionName = milvusConfig.getCollectionName();
        
        List<String> outputFields = Arrays.asList(FIELD_DOCUMENT_ID, FIELD_CHUNK_ID, FIELD_CONTENT);
        
        SearchParam searchParam = SearchParam.newBuilder()
                .withCollectionName(collectionName)
                .withMetricType(MetricType.valueOf(milvusConfig.getMetricType()))
                .withOutFields(outputFields)
                .withTopK(topK)
                .withVectors(List.of(toFloatList(queryEmbedding)))
                .withVectorFieldName(FIELD_EMBEDDING)
                .withParams("{\"nprobe\":10}")
                .build();

        R<SearchResults> searchResult = milvusClient.search(searchParam);
        if (searchResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to search vectors: {}", searchResult.getMessage());
            return Collections.emptyList();
        }

        SearchResultsWrapper wrapper = new SearchResultsWrapper(searchResult.getData().getResults());
        List<VectorSearchResult> results = new ArrayList<>();

        for (int i = 0; i < wrapper.getRowRecords(0).size(); i++) {
            QueryResultsWrapper.RowRecord row = wrapper.getRowRecords(0).get(i);
            
            VectorSearchResult result = new VectorSearchResult();
            result.setDocumentId((Long) row.get(FIELD_DOCUMENT_ID));
            result.setChunkId((String) row.get(FIELD_CHUNK_ID));
            result.setContent((String) row.get(FIELD_CONTENT));
            result.setScore(wrapper.getIDScore(0).get(i).getScore());
            
            results.add(result);
        }

        log.info("Found {} similar documents", results.size());
        return results;
    }

    @Override
    public List<SearchResult> searchSimilar(String collectionName, List<Float> queryVector, int topK, float similarityThreshold) {
        List<String> outputFields = Arrays.asList(FIELD_DOCUMENT_ID, FIELD_CHUNK_ID, FIELD_CONTENT);
        
        SearchParam searchParam = SearchParam.newBuilder()
                .withCollectionName(collectionName)
                .withMetricType(MetricType.valueOf(milvusConfig.getMetricType()))
                .withOutFields(outputFields)
                .withTopK(topK)
                .withVectors(List.of(queryVector))
                .withVectorFieldName(FIELD_EMBEDDING)
                .withParams("{\"nprobe\":10}")
                .build();

        R<SearchResults> searchResult = milvusClient.search(searchParam);
        if (searchResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to search vectors: {}", searchResult.getMessage());
            return Collections.emptyList();
        }

        SearchResultsWrapper wrapper = new SearchResultsWrapper(searchResult.getData().getResults());
        List<SearchResult> results = new ArrayList<>();

        for (int i = 0; i < wrapper.getRowRecords(0).size(); i++) {
            QueryResultsWrapper.RowRecord row = wrapper.getRowRecords(0).get(i);
            float score = wrapper.getIDScore(0).get(i).getScore();
            
            // 过滤低于阈值的结果
            if (score < similarityThreshold) {
                continue;
            }
            
            SearchResult result = new SearchResult();
            result.setDocumentId((Long) row.get(FIELD_DOCUMENT_ID));
            result.setChunkId((String) row.get(FIELD_CHUNK_ID));
            result.setContent((String) row.get(FIELD_CONTENT));
            result.setScore(score);
            result.setCollectionName(collectionName);
            
            results.add(result);
        }

        log.info("Found {} similar documents with threshold {}", results.size(), similarityThreshold);
        return results;
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        String collectionName = milvusConfig.getCollectionName();
        
        String expr = FIELD_DOCUMENT_ID + " == " + documentId;
        
        DeleteParam deleteParam = DeleteParam.newBuilder()
                .withCollectionName(collectionName)
                .withExpr(expr)
                .build();

        R<MutationResult> deleteResult = milvusClient.delete(deleteParam);
        if (deleteResult.getStatus() != R.Status.Success.getCode()) {
            log.error("Failed to delete vectors: {}", deleteResult.getMessage());
        } else {
            log.info("Deleted vectors for document {}", documentId);
        }
    }

    @Override
    public long getVectorCount() {
        String collectionName = milvusConfig.getCollectionName();
        
        R<GetCollectionStatisticsResponse> statsResult = milvusClient.getCollectionStatistics(
                GetCollectionStatisticsParam.newBuilder()
                        .withCollectionName(collectionName)
                        .build()
        );
        
        if (statsResult.getStatus() != R.Status.Success.getCode()) {
            return 0;
        }
        
        return statsResult.getData().getStatsList().stream()
                .filter(s -> s.getKey().equals("row_count"))
                .map(s -> Long.parseLong(s.getValue()))
                .findFirst()
                .orElse(0L);
    }

    private List<Float> toFloatList(float[] array) {
        List<Float> list = new ArrayList<>(array.length);
        for (float f : array) {
            list.add(f);
        }
        return list;
    }

    private String truncateContent(String content) {
        // Milvus VarChar 最大 65535
        if (content.length() > 60000) {
            return content.substring(0, 60000);
        }
        return content;
    }
}
