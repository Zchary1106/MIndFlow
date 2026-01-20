package com.enterprise.knowledge.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * AI Service Client with Circuit Breaker
 * Calls embedding and LLM services with resilience protection
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class AIServiceClient {

    @Value("${ai-service.embedding-url:http://localhost:8001}")
    private String embeddingUrl;

    @Value("${ai-service.llm-url:http://localhost:8002}")
    private String llmUrl;

    @Value("${ai-service.mock-enabled:true}")
    private boolean mockEnabled;

    private final RestTemplate restTemplate = new RestTemplate();
    private final CircuitBreaker circuitBreaker;

    public AIServiceClient(CircuitBreakerRegistry circuitBreakerRegistry) {
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("aiService");
        log.info("AIServiceClient initialized with circuit breaker");
    }

    /**
     * Get embedding for text with circuit breaker protection
     */
    public float[] getEmbedding(String text) {
        Supplier<float[]> decoratedSupplier = CircuitBreaker
            .decorateSupplier(circuitBreaker, () -> doGetEmbedding(text));
        
        try {
            return decoratedSupplier.get();
        } catch (CallNotPermittedException e) {
            log.warn("Circuit breaker is OPEN for embedding service, using fallback");
            return getEmbeddingFallback(text);
        } catch (Exception e) {
            log.error("Error getting embedding: {}", e.getMessage());
            return getEmbeddingFallback(text);
        }
    }

    /**
     * Actual embedding call
     */
    private float[] doGetEmbedding(String text) {
        String url = embeddingUrl + "/api/embed";

        Map<String, Object> request = new HashMap<>();
        request.put("text", text);
        request.put("normalize", true);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        EmbeddingResponse response = restTemplate.postForObject(url, entity, EmbeddingResponse.class);

        if (response != null && response.getEmbedding() != null) {
            List<Float> embedding = response.getEmbedding();
            float[] result = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                result[i] = embedding.get(i);
            }
            return result;
        }
        throw new RuntimeException("Empty embedding response");
    }

    /**
     * Fallback for embedding - returns mock embedding
     */
    private float[] getEmbeddingFallback(String text) {
        if (!mockEnabled) {
            log.error("Embedding service unavailable and mock is disabled");
            return new float[0];
        }
        
        log.info("Using mock embedding for text: {}...", text.substring(0, Math.min(50, text.length())));
        // 返回模拟的 768 维向量（常见的 embedding 维度）
        float[] mockEmbedding = new float[768];
        int hash = text.hashCode();
        for (int i = 0; i < 768; i++) {
            mockEmbedding[i] = (float) Math.sin(hash + i) * 0.1f;
        }
        return mockEmbedding;
    }

    /**
     * Generate answer using LLM with circuit breaker protection
     */
    public LLMResponse generateAnswer(String question, String context, String model, int maxTokens) {
        Supplier<LLMResponse> decoratedSupplier = CircuitBreaker
            .decorateSupplier(circuitBreaker, () -> doGenerateAnswer(question, context, model, maxTokens));
        
        try {
            return decoratedSupplier.get();
        } catch (CallNotPermittedException e) {
            log.warn("Circuit breaker is OPEN for LLM service, using fallback");
            return generateAnswerFallback(question, context);
        } catch (Exception e) {
            log.error("Error generating answer: {}", e.getMessage());
            return generateAnswerFallback(question, context);
        }
    }

    /**
     * Actual LLM call
     */
    private LLMResponse doGenerateAnswer(String question, String context, String model, int maxTokens) {
        String url = llmUrl + "/api/generate";

        Map<String, Object> request = new HashMap<>();
        request.put("question", question);
        request.put("context", context);
        request.put("model", model);
        request.put("max_tokens", maxTokens);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        LLMResponse response = restTemplate.postForObject(url, entity, LLMResponse.class);
        if (response == null) {
            throw new RuntimeException("Empty LLM response");
        }
        return response;
    }

    /**
     * Fallback for LLM - returns a helpful message
     */
    private LLMResponse generateAnswerFallback(String question, String context) {
        if (!mockEnabled) {
            LLMResponse response = new LLMResponse();
            response.setAnswer("抱歉，AI 服务暂时不可用，请稍后重试。");
            response.setModelUsed("fallback");
            response.setTokensUsed(0);
            response.setResponseTimeMs(0);
            return response;
        }
        
        log.info("Using mock LLM response for question: {}...", question.substring(0, Math.min(50, question.length())));
        
        LLMResponse response = new LLMResponse();
        
        // 根据问题类型生成模拟回答
        String answer;
        if (context != null && !context.isEmpty()) {
            answer = String.format(
                "根据提供的知识库内容，关于「%s」的回答如下：\n\n" +
                "这是一个模拟回答（AI 服务当前不可用）。在正常情况下，系统会基于以下上下文生成智能回答：\n" +
                "---\n%s\n---\n\n" +
                "请稍后重试以获取真实的 AI 回答。",
                question.length() > 30 ? question.substring(0, 30) + "..." : question,
                context.length() > 200 ? context.substring(0, 200) + "..." : context
            );
        } else {
            answer = String.format(
                "关于「%s」的问题：\n\n" +
                "这是一个模拟回答（AI 服务当前不可用）。系统正在使用降级模式运行。\n\n" +
                "您可以：\n" +
                "1. 稍后重试\n" +
                "2. 查看相关文档\n" +
                "3. 联系技术支持",
                question.length() > 50 ? question.substring(0, 50) + "..." : question
            );
        }
        
        response.setAnswer(answer);
        response.setModelUsed("mock-fallback");
        response.setTokensUsed(answer.length());
        response.setResponseTimeMs(10);
        
        return response;
    }

    /**
     * Get circuit breaker state
     */
    public Map<String, Object> getCircuitBreakerStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("name", circuitBreaker.getName());
        status.put("state", circuitBreaker.getState().name());
        status.put("failureRate", circuitBreaker.getMetrics().getFailureRate());
        status.put("slowCallRate", circuitBreaker.getMetrics().getSlowCallRate());
        status.put("numberOfBufferedCalls", circuitBreaker.getMetrics().getNumberOfBufferedCalls());
        status.put("numberOfFailedCalls", circuitBreaker.getMetrics().getNumberOfFailedCalls());
        status.put("numberOfSuccessfulCalls", circuitBreaker.getMetrics().getNumberOfSuccessfulCalls());
        return status;
    }

    /**
     * Generate embedding for text (returns List<Float>)
     */
    public List<Float> generateEmbedding(String text) {
        float[] embedding = getEmbedding(text);
        List<Float> result = new ArrayList<>(embedding.length);
        for (float f : embedding) {
            result.add(f);
        }
        return result;
    }

    /**
     * Chat with AI (simple text response)
     */
    public String chat(String prompt) {
        try {
            LLMResponse response = generateAnswer(prompt, "", "claude", 1000);
            return response.getAnswer();
        } catch (Exception e) {
            log.error("Chat failed: {}", e.getMessage());
            return "Sorry, I couldn't process your request.";
        }
    }

    /**
     * Generate answer with 3 parameters (uses default maxTokens)
     */
    public LLMResponse generateAnswer(String question, String context, String model) {
        return generateAnswer(question, context, model, 1000);
    }

    /**
     * Summarize text
     */
    public String summarize(String text, int maxLength) {
        String prompt = "Please summarize the following text in about " + maxLength + " words:\n\n" + text;
        return chat(prompt);
    }

    @Data
    public static class EmbeddingResponse {
        private List<Float> embedding;
        private Integer dimension;
        private String model;
    }

    @Data
    public static class LLMResponse {
        private String answer;
        
        @JsonProperty("model_used")
        private String modelUsed;
        
        @JsonProperty("tokens_used")
        private Integer tokensUsed;
        
        @JsonProperty("response_time_ms")
        private Integer responseTimeMs;
    }
}
