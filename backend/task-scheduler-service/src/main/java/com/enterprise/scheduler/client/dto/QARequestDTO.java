package com.enterprise.scheduler.client.dto;

import lombok.Data;

/**
 * 问答请求 DTO
 */
@Data
public class QARequestDTO {
    
    /**
     * 问题内容
     */
    private String question;
    
    /**
     * 知识库 ID（可选）
     */
    private Long knowledgeBaseId;
    
    /**
     * 用户 ID
     */
    private Long userId;
    
    /**
     * 会话 ID
     */
    private String sessionId;
    
    /**
     * 最大返回 Token 数
     */
    private Integer maxTokens;
    
    /**
     * 温度参数
     */
    private Double temperature;
}
