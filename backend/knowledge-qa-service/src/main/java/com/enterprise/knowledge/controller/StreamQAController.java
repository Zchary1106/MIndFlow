package com.enterprise.knowledge.controller;

import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.service.StreamQAService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 流式问答控制器
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/qa/stream")
@RequiredArgsConstructor
@Tag(name = "Stream QA", description = "流式问答接口")
public class StreamQAController {

    private final StreamQAService streamQAService;

    @PostMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "流式问答", description = "使用 SSE 返回流式回答")
    public SseEmitter streamAsk(@RequestBody QARequestDTO request) {
        log.info("Received stream QA request: {}", request.getQuestion());
        
        // 创建 SSE 发射器，超时时间 5 分钟
        SseEmitter emitter = new SseEmitter(300000L);
        
        // 设置回调
        emitter.onCompletion(() -> log.info("SSE completed for question: {}", request.getQuestion()));
        emitter.onTimeout(() -> log.warn("SSE timeout for question: {}", request.getQuestion()));
        emitter.onError(e -> log.error("SSE error for question: {}", request.getQuestion(), e));
        
        // 异步处理流式响应
        streamQAService.streamAnswer(request, emitter);
        
        return emitter;
    }

    @GetMapping(value = "/test", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "测试流式响应", description = "测试 SSE 是否正常工作")
    public SseEmitter testStream() {
        SseEmitter emitter = new SseEmitter(30000L);
        
        new Thread(() -> {
            try {
                for (int i = 1; i <= 10; i++) {
                    emitter.send(SseEmitter.event()
                            .name("message")
                            .data("Test message " + i));
                    Thread.sleep(500);
                }
                emitter.send(SseEmitter.event()
                        .name("done")
                        .data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        }).start();
        
        return emitter;
    }
}
