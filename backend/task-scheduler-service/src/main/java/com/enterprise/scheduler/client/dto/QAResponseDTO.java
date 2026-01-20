package com.enterprise.scheduler.client.dto;

import lombok.Data;
import java.util.List;

/**
 * 问答响应 DTO
 */
@Data
public class QAResponseDTO {
    
    /**
     * 是否成功
     */
    private Boolean success = true;
    
    /**
     * 回答内容
     */
    private String answer;
    
    /**
     * 引用的文档
     */
    private List<DocumentReference> references;
    
    /**
     * 使用的模型
     */
    private String model;
    
    /**
     * Token 使用量
     */
    private Integer tokensUsed;
    
    /**
     * 响应时间（毫秒）
     */
    private Long responseTimeMs;
    
    /**
     * 错误信息
     */
    private String errorMessage;
    
    /**
     * 文档引用
     */
    @Data
    public static class DocumentReference {
        private Long documentId;
        private String documentName;
        private String content;
        private Double score;
    }
}
