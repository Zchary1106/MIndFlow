package com.enterprise.common.security.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Audit Log Entity
 * Records operation audit information
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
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
     * HTTP method (GET, POST, PUT, DELETE)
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
     * Client IP address
     */
    private String clientIp;

    /**
     * User agent
     */
    private String userAgent;

    /**
     * Operation status: SUCCESS, FAILURE
     */
    private String status;

    /**
     * Error message if failed
     */
    private String errorMessage;

    /**
     * Execution time in milliseconds
     */
    private Long executionTime;

    /**
     * Operation time
     */
    private LocalDateTime operationTime;

    /**
     * Creation time
     */
    private LocalDateTime createdAt;

    // ============ Status Constants ============
    
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILURE = "FAILURE";
}
