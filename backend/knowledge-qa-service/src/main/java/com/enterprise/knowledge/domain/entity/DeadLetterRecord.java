package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Dead Letter Record Entity
 * Stores failed messages for analysis and retry
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("dead_letter_record")
public class DeadLetterRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Original exchange name */
    private String originalExchange;

    /** Original routing key */
    private String originalRoutingKey;

    /** Original queue name */
    private String originalQueue;

    /** Message body (JSON string) */
    @TableField(value = "message_body")
    private String messageBody;

    /** Message type/class name */
    private String messageType;

    /** Failure reason */
    private String failureReason;

    /** Retry count before entering DLQ */
    private Integer retryCount;

    /** Status: PENDING, RETRIED, IGNORED, RESOLVED */
    private String status;

    /** Error stack trace */
    @TableField(value = "error_stack")
    private String errorStack;

    /** Handler notes (manual comments) */
    private String handlerNotes;

    /** Who handled this record */
    private String handledBy;

    /** When it was handled */
    private LocalDateTime handledAt;

    /** Creation time */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** Update time */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
