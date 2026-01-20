package com.enterprise.knowledge.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Milvus 向量数据库配置
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "milvus")
public class MilvusConfig {

    /**
     * Milvus 服务地址
     */
    private String host = "localhost";

    /**
     * Milvus 服务端口
     */
    private int port = 19530;

    /**
     * 集合名称
     */
    private String collectionName = "document_vectors";

    /**
     * 向量维度 (OpenAI ada-002 = 1536, 自定义模型可能不同)
     */
    private int dimension = 1536;

    /**
     * 索引类型
     */
    private String indexType = "IVF_FLAT";

    /**
     * 相似度度量类型
     */
    private String metricType = "COSINE";

    /**
     * 搜索时返回的最大结果数
     */
    private int topK = 5;

    /**
     * 是否启用 Milvus (false 时使用内存向量存储)
     */
    private boolean enabled = false;

    @Bean
    public MilvusServiceClient milvusClient() {
        if (!enabled) {
            log.info("Milvus is disabled, using in-memory vector store");
            return null;
        }

        try {
            ConnectParam connectParam = ConnectParam.newBuilder()
                    .withHost(host)
                    .withPort(port)
                    .build();
            
            MilvusServiceClient client = new MilvusServiceClient(connectParam);
            log.info("Connected to Milvus at {}:{}", host, port);
            return client;
        } catch (Exception e) {
            log.error("Failed to connect to Milvus: {}", e.getMessage());
            return null;
        }
    }
}
