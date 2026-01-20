package com.enterprise.knowledge.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

/**
 * 动态配置
 * 支持 Nacos 配置中心实时刷新
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Data
@Configuration
@RefreshScope
@ConfigurationProperties(prefix = "ai-service")
public class AIServiceProperties {

    /**
     * Embedding 服务地址
     */
    private String embeddingUrl = "http://localhost:8001";

    /**
     * LLM 服务地址
     */
    private String llmUrl = "http://localhost:8002";

    /**
     * 是否启用 Mock 模式
     */
    private boolean mockEnabled = true;

    /**
     * 请求超时时间（秒）
     */
    private int timeout = 30;

    /**
     * 最大重试次数
     */
    private int maxRetries = 3;

    /**
     * 默认模型
     */
    private String defaultModel = "gpt-3.5-turbo";

    /**
     * 默认 Temperature
     */
    private double defaultTemperature = 0.7;

    /**
     * 默认最大 Token 数
     */
    private int defaultMaxTokens = 2048;
}
