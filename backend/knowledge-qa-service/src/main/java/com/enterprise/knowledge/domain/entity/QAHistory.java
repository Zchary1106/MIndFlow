package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * QA History entity
 */
@Data
@TableName("qa_history")
public class QAHistory {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** User ID */
    private Long userId;

    /** Knowledge Base ID */
    private Long knowledgeBaseId;

    /** Question */
    private String question;

    /** Answer */
    private String answer;

    /** Source documents (JSON) */
    private String sourceDocuments;

    /** Model used */
    private String model;

    /** Tokens used */
    private Integer tokensUsed;

    /** Response time in milliseconds */
    private Integer responseTimeMs;

    /** Response time (alias for responseTimeMs) */
    @TableField(exist = false)
    private Integer responseTime;

    /** User rating (1-5) */
    private Integer rating;

    /** User feedback */
    private String feedback;

    /** Source document IDs (comma separated) */
    private String sourceDocIds;

    /** Created time */
    private LocalDateTime createdAt;

    /** Create time (alias for createdAt) */
    @TableField(exist = false)
    private LocalDateTime createTime;

    public void setResponseTime(int responseTime) {
        this.responseTime = responseTime;
        this.responseTimeMs = responseTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
        this.createdAt = createTime;
    }
}
