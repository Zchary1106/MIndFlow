package com.enterprise.knowledge.audit.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Audit Log Entity
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("audit_log")
public class AuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * Trace ID for distributed tracing
     */
    private String traceId;

    /**
     * User ID
     */
    private Long userId;

    /**
     * Username
     */
    private String username;

    /**
     * Module name
     */
    private String module;

    /**
     * Operation type
     */
    private String operation;

    /**
     * Business type (QUERY, CREATE, UPDATE, DELETE, etc.)
     */
    private String businessType;

    /**
     * Operation description
     */
    private String description;

    /**
     * Request URL
     */
    private String requestUrl;

    /**
     * HTTP method
     */
    private String requestMethod;

    /**
     * Target class and method
     */
    private String targetMethod;

    /**
     * Request parameters (JSON)
     */
    private String requestParams;

    /**
     * Response result (JSON)
     */
    private String responseResult;

    /**
     * Client IP
     */
    private String clientIp;

    /**
     * User agent
     */
    private String userAgent;

    /**
     * Status: SUCCESS, FAILURE
     */
    private String status;

    /**
     * Error message
     */
    private String errorMessage;

    /**
     * Execution time in ms
     */
    private Long executionTime;

    /**
     * Operation time
     */
    private LocalDateTime operationTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
