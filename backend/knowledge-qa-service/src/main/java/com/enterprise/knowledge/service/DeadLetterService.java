package com.enterprise.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.knowledge.domain.entity.DeadLetterRecord;
import com.enterprise.knowledge.mapper.DeadLetterRecordMapper;
import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Dead Letter Service
 * Handles dead letter storage, retrieval, and retry operations
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterService {

    private final DeadLetterRecordMapper deadLetterRecordMapper;
    private final RabbitTemplate rabbitTemplate;
    private final EmailAlertService emailAlertService;

    /**
     * Store a dead letter message
     */
    @Transactional
    public DeadLetterRecord storeDeadLetter(Object message, Map<String, Object> deathInfo) {
        DeadLetterRecord record = DeadLetterRecord.builder()
                .messageBody(serializeMessage(message))
                .messageType(message.getClass().getSimpleName())
                .originalExchange(extractFromDeath(deathInfo, "exchange"))
                .originalQueue(extractFromDeath(deathInfo, "queue"))
                .originalRoutingKey(extractFromDeath(deathInfo, "routing-keys"))
                .failureReason(extractFromDeath(deathInfo, "reason"))
                .retryCount(extractRetryCount(deathInfo))
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        deadLetterRecordMapper.insert(record);
        log.info("Dead letter stored: id={}, queue={}", record.getId(), record.getOriginalQueue());

        // Send alert email
        emailAlertService.sendDeadLetterAlert(record);

        return record;
    }

    /**
     * Get all pending dead letters
     */
    public List<DeadLetterRecord> getPendingDeadLetters() {
        return deadLetterRecordMapper.findAllPending();
    }

    /**
     * Get pending dead letters with pagination
     */
    public Page<DeadLetterRecord> getPendingDeadLetters(int page, int size) {
        Page<DeadLetterRecord> pageRequest = new Page<>(page, size);
        LambdaQueryWrapper<DeadLetterRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DeadLetterRecord::getStatus, "PENDING")
               .orderByDesc(DeadLetterRecord::getCreatedAt);
        return deadLetterRecordMapper.selectPage(pageRequest, wrapper);
    }

    /**
     * Get dead letter by ID
     */
    public DeadLetterRecord getById(Long id) {
        return deadLetterRecordMapper.selectById(id);
    }

    /**
     * Count pending dead letters
     */
    public Long countPending() {
        return deadLetterRecordMapper.countPending();
    }

    /**
     * Retry a dead letter message
     */
    @Transactional
    public boolean retryDeadLetter(Long id, String operatorName) {
        DeadLetterRecord record = deadLetterRecordMapper.selectById(id);
        if (record == null) {
            log.warn("Dead letter not found: {}", id);
            return false;
        }

        if (!"PENDING".equals(record.getStatus())) {
            log.warn("Dead letter already processed: id={}, status={}", id, record.getStatus());
            return false;
        }

        try {
            // Resend to original exchange/routing key
            String exchange = record.getOriginalExchange();
            String routingKey = record.getOriginalRoutingKey();

            if (exchange == null || exchange.isEmpty()) {
                // Default to document exchange if unknown
                exchange = RabbitMQConfig.EXCHANGE_DOCUMENT;
                routingKey = RabbitMQConfig.ROUTING_DOCUMENT_PROCESS;
            }

            rabbitTemplate.convertAndSend(exchange, routingKey, record.getMessageBody());

            // Update record status
            record.setStatus("RETRIED");
            record.setHandledBy(operatorName);
            record.setHandledAt(LocalDateTime.now());
            record.setUpdatedAt(LocalDateTime.now());
            deadLetterRecordMapper.updateById(record);

            log.info("Dead letter retried: id={}, exchange={}, routingKey={}", id, exchange, routingKey);
            return true;

        } catch (Exception e) {
            log.error("Failed to retry dead letter: id={}", id, e);
            record.setHandlerNotes("Retry failed: " + e.getMessage());
            record.setUpdatedAt(LocalDateTime.now());
            deadLetterRecordMapper.updateById(record);
            return false;
        }
    }

    /**
     * Mark dead letter as ignored
     */
    @Transactional
    public boolean ignoreDeadLetter(Long id, String operatorName, String reason) {
        DeadLetterRecord record = deadLetterRecordMapper.selectById(id);
        if (record == null) {
            return false;
        }

        record.setStatus("IGNORED");
        record.setHandledBy(operatorName);
        record.setHandledAt(LocalDateTime.now());
        record.setHandlerNotes(reason);
        record.setUpdatedAt(LocalDateTime.now());
        deadLetterRecordMapper.updateById(record);

        log.info("Dead letter ignored: id={}, reason={}", id, reason);
        return true;
    }

    /**
     * Mark dead letter as resolved
     */
    @Transactional
    public boolean resolveDeadLetter(Long id, String operatorName, String resolution) {
        DeadLetterRecord record = deadLetterRecordMapper.selectById(id);
        if (record == null) {
            return false;
        }

        record.setStatus("RESOLVED");
        record.setHandledBy(operatorName);
        record.setHandledAt(LocalDateTime.now());
        record.setHandlerNotes(resolution);
        record.setUpdatedAt(LocalDateTime.now());
        deadLetterRecordMapper.updateById(record);

        log.info("Dead letter resolved: id={}", id);
        return true;
    }

    /**
     * Batch retry all pending dead letters for a queue
     */
    @Transactional
    public int batchRetry(String queue, String operatorName) {
        List<DeadLetterRecord> records = deadLetterRecordMapper.findByOriginalQueue(queue);
        int successCount = 0;

        for (DeadLetterRecord record : records) {
            if (retryDeadLetter(record.getId(), operatorName)) {
                successCount++;
            }
        }

        log.info("Batch retry completed: queue={}, success={}, total={}", 
                queue, successCount, records.size());
        return successCount;
    }

    // ==================== Helper Methods ====================

    private String serializeMessage(Object message) {
        if (message == null) return null;
        if (message instanceof String) return (String) message;
        try {
            return com.alibaba.fastjson2.JSON.toJSONString(message);
        } catch (Exception e) {
            return message.toString();
        }
    }

    @SuppressWarnings("unchecked")
    private String extractFromDeath(Map<String, Object> deathInfo, String key) {
        if (deathInfo == null) return null;
        
        // x-death is usually a List of Maps
        Object death = deathInfo.get("x-death");
        if (death instanceof List) {
            List<Map<String, Object>> deathList = (List<Map<String, Object>>) death;
            if (!deathList.isEmpty()) {
                Object value = deathList.get(0).get(key);
                if (value instanceof List) {
                    return ((List<?>) value).isEmpty() ? null : ((List<?>) value).get(0).toString();
                }
                return value != null ? value.toString() : null;
            }
        }
        
        // Direct access
        Object value = deathInfo.get(key);
        return value != null ? value.toString() : null;
    }

    @SuppressWarnings("unchecked")
    private Integer extractRetryCount(Map<String, Object> deathInfo) {
        if (deathInfo == null) return 0;
        
        Object death = deathInfo.get("x-death");
        if (death instanceof List) {
            List<Map<String, Object>> deathList = (List<Map<String, Object>>) death;
            if (!deathList.isEmpty()) {
                Object count = deathList.get(0).get("count");
                if (count instanceof Number) {
                    return ((Number) count).intValue();
                }
            }
        }
        return 0;
    }
}
