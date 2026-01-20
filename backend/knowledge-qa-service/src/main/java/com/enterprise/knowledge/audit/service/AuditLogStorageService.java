package com.enterprise.knowledge.audit.service;

import com.enterprise.common.security.aspect.AuditLogAspect;
import com.enterprise.common.security.domain.AuditLogRecord;
import com.enterprise.knowledge.audit.entity.AuditLog;
import com.enterprise.knowledge.audit.mapper.AuditLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Audit Log Storage Service
 * Implements async storage of audit logs to database
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogStorageService implements AuditLogAspect.AuditLogStorage {

    private final AuditLogMapper auditLogMapper;

    @Async
    @Override
    public void save(AuditLogRecord record) {
        try {
            AuditLog entity = convertToEntity(record);
            auditLogMapper.insert(entity);
            
            log.debug("Audit log saved: traceId={}, module={}, operation={}", 
                    record.getTraceId(), record.getModule(), record.getOperation());
        } catch (Exception e) {
            log.error("Failed to save audit log: {}", e.getMessage(), e);
            // Don't throw - audit log failure shouldn't affect business
        }
    }

    /**
     * Convert domain record to entity
     */
    private AuditLog convertToEntity(AuditLogRecord record) {
        return AuditLog.builder()
                .traceId(record.getTraceId())
                .userId(record.getUserId())
                .username(record.getUsername())
                .module(record.getModule())
                .operation(record.getOperation())
                .businessType(record.getBusinessType())
                .description(record.getDescription())
                .requestUrl(record.getRequestUrl())
                .requestMethod(record.getRequestMethod())
                .targetMethod(record.getTargetMethod())
                .requestParams(record.getRequestParams())
                .responseResult(record.getResponseResult())
                .clientIp(record.getClientIp())
                .userAgent(record.getUserAgent())
                .status(record.getStatus())
                .errorMessage(record.getErrorMessage())
                .executionTime(record.getExecutionTime())
                .operationTime(record.getOperationTime())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
