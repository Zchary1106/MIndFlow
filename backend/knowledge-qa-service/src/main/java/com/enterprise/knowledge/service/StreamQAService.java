package com.enterprise.knowledge.service;

import com.enterprise.knowledge.domain.dto.QARequestDTO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 流式问答服务接口
 * 
 * @author Enterprise AI Team
 */
public interface StreamQAService {

    /**
     * 流式返回问答结果
     *
     * @param request QA 请求
     * @param emitter SSE 发射器
     */
    void streamAnswer(QARequestDTO request, SseEmitter emitter);
}
