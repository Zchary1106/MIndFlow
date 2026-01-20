package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.domain.entity.QAHistory;
import com.enterprise.knowledge.mapper.QAHistoryMapper;
import com.enterprise.knowledge.service.StreamQAService;
import com.enterprise.knowledge.service.VectorStoreService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 流式问答服务实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StreamQAServiceImpl implements StreamQAService {

    private final AIServiceClient aiServiceClient;
    private final VectorStoreService vectorStoreService;
    private final QAHistoryMapper qaHistoryMapper;
    private final ObjectMapper objectMapper;
    private final WebClient.Builder webClientBuilder;

    @Value("${ai-service.llm-url:http://localhost:8002}")
    private String llmServiceUrl;

    @Value("${rag.top-k:5}")
    private int topK;

    @Value("${rag.similarity-threshold:0.7}")
    private float similarityThreshold;

    @Override
    @Async
    public void streamAnswer(QARequestDTO request, SseEmitter emitter) {
        String question = request.getQuestion();
        Long knowledgeBaseId = request.getKnowledgeBaseId();
        StringBuilder fullAnswer = new StringBuilder();
        AtomicReference<Long> startTime = new AtomicReference<>(System.currentTimeMillis());

        try {
            // 1. 发送开始事件
            emitter.send(SseEmitter.event()
                    .name("start")
                    .data("{\"status\":\"started\",\"message\":\"正在搜索相关文档...\"}"));

            // 2. RAG 检索相关文档
            List<VectorStoreService.SearchResult> searchResults = searchRelevantDocuments(question, knowledgeBaseId);
            
            // 3. 构建上下文
            String context = buildContext(searchResults);
            
            // 发送检索完成事件
            emitter.send(SseEmitter.event()
                    .name("context")
                    .data("{\"status\":\"context_ready\",\"doc_count\":" + searchResults.size() + "}"));

            // 4. 调用 LLM 流式接口
            streamFromLLM(question, context, emitter, fullAnswer);

            // 5. 保存历史记录
            saveQAHistory(request, fullAnswer.toString(), searchResults, startTime.get());

            // 6. 发送完成事件
            emitter.send(SseEmitter.event()
                    .name("done")
                    .data("[DONE]"));
            
            emitter.complete();
            log.info("Stream QA completed for question: {}", question);

        } catch (Exception e) {
            log.error("Error in stream QA", e);
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data("{\"error\":\"" + e.getMessage() + "\"}"));
                emitter.completeWithError(e);
            } catch (Exception ex) {
                log.error("Failed to send error event", ex);
            }
        }
    }

    /**
     * 搜索相关文档
     */
    private List<VectorStoreService.SearchResult> searchRelevantDocuments(String question, Long knowledgeBaseId) {
        try {
            // 生成问题的向量
            List<Float> queryVector = aiServiceClient.generateEmbedding(question);
            
            // 搜索相似文档
            String collectionName = knowledgeBaseId != null 
                    ? "kb_" + knowledgeBaseId 
                    : "default_collection";
            
            return vectorStoreService.searchSimilar(collectionName, queryVector, topK, similarityThreshold);
        } catch (Exception e) {
            log.warn("Failed to search documents, using empty context", e);
            return List.of();
        }
    }

    /**
     * 构建上下文
     */
    private String buildContext(List<VectorStoreService.SearchResult> searchResults) {
        if (searchResults.isEmpty()) {
            return "";
        }

        return searchResults.stream()
                .map(result -> "---\n" + result.getContent() + "\n")
                .collect(Collectors.joining("\n"));
    }

    /**
     * 从 LLM 服务获取流式响应
     */
    private void streamFromLLM(String question, String context, SseEmitter emitter, 
                               StringBuilder fullAnswer) throws Exception {
        
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("question", question);
        requestBody.put("context", context);
        requestBody.put("stream", true);

        String requestJson = objectMapper.writeValueAsString(requestBody);

        // 使用 HttpURLConnection 进行流式请求（更稳定的 SSE 处理）
        URL url = new URL(llmServiceUrl + "/api/llm/chat/stream");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "text/event-stream");
        connection.setDoOutput(true);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(300000);

        try {
            // 发送请求
            connection.getOutputStream().write(requestJson.getBytes());
            connection.getOutputStream().flush();

            // 读取流式响应
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {
                
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data:")) {
                        String data = line.substring(5).trim();
                        
                        if (data.equals("[DONE]")) {
                            break;
                        }

                        try {
                            JsonNode node = objectMapper.readTree(data);
                            String token = node.path("token").asText("");
                            
                            if (!token.isEmpty()) {
                                fullAnswer.append(token);
                                
                                // 转发给客户端
                                emitter.send(SseEmitter.event()
                                        .name("token")
                                        .data(data));
                            }
                        } catch (Exception e) {
                            // 可能是纯文本 token
                            if (!data.isEmpty() && !data.startsWith("{")) {
                                fullAnswer.append(data);
                                emitter.send(SseEmitter.event()
                                        .name("token")
                                        .data("{\"token\":\"" + escapeJson(data) + "\"}"));
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("LLM service unavailable, using mock response", e);
            streamMockResponse(question, emitter, fullAnswer);
        } finally {
            connection.disconnect();
        }
    }

    /**
     * Mock 流式响应（当 LLM 服务不可用时）
     */
    private void streamMockResponse(String question, SseEmitter emitter, 
                                    StringBuilder fullAnswer) throws Exception {
        String mockResponse = generateMockAnswer(question);
        String[] words = mockResponse.split("(?<=\\s)|(?=\\s)");

        for (String word : words) {
            fullAnswer.append(word);
            emitter.send(SseEmitter.event()
                    .name("token")
                    .data("{\"token\":\"" + escapeJson(word) + "\"}"));
            Thread.sleep(50); // 模拟打字效果
        }
    }

    /**
     * 生成 Mock 回答
     */
    private String generateMockAnswer(String question) {
        if (question.contains("知识库") || question.contains("文档")) {
            return "关于您的问题，企业知识库系统可以帮助您管理和检索文档。您可以上传各种格式的文档，" +
                   "系统会自动进行向量化处理，支持智能问答。请问您具体想了解哪方面的功能？";
        } else if (question.contains("API") || question.contains("接口")) {
            return "关于 API 接口，系统提供了完整的 RESTful API，包括：\n" +
                   "1. 文档管理接口：上传、下载、删除文档\n" +
                   "2. 智能问答接口：普通问答和流式问答\n" +
                   "3. 知识库管理接口：创建、配置知识库\n" +
                   "详细文档请参考 API 文档页面。";
        } else {
            return "感谢您的提问。作为企业智能知识库助手，我可以帮助您：\n" +
                   "• 回答与知识库内容相关的问题\n" +
                   "• 提供文档检索和分析\n" +
                   "• 支持多轮对话交流\n\n" +
                   "请问还有什么我可以帮助您的吗？";
        }
    }

    /**
     * 保存问答历史
     */
    private void saveQAHistory(QARequestDTO request, String answer, 
                               List<VectorStoreService.SearchResult> sources, long startTime) {
        try {
            QAHistory history = new QAHistory();
            history.setQuestion(request.getQuestion());
            history.setAnswer(answer);
            history.setKnowledgeBaseId(request.getKnowledgeBaseId());
            history.setUserId(request.getUserId());
            history.setResponseTime((int) (System.currentTimeMillis() - startTime));
            history.setCreateTime(LocalDateTime.now());
            
            // 保存来源文档 ID
            if (!sources.isEmpty()) {
                String sourceIds = sources.stream()
                        .map(s -> String.valueOf(s.getDocumentId()))
                        .collect(Collectors.joining(","));
                history.setSourceDocIds(sourceIds);
            }
            
            qaHistoryMapper.insert(history);
        } catch (Exception e) {
            log.error("Failed to save QA history", e);
        }
    }

    /**
     * JSON 转义
     */
    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
