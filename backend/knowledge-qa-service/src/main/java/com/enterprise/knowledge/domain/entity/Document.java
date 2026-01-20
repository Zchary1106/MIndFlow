package com.enterprise.knowledge.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.enterprise.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Document entity
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("document")
public class Document extends BaseEntity {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** Document title */
    private String title;

    /** Original file name */
    private String fileName;

    /** File type (PDF, DOC, TXT) */
    private String fileType;

    /** File size in bytes */
    private Long fileSize;

    /** Storage path in MinIO */
    private String path;

    /** File path alias */
    private String filePath;

    /** Uploader user ID */
    private Long uploaderId;

    /** Document status */
    private String status;

    /** Vector processing status */
    private String vectorStatus;

    /** Milvus vector ID */
    private String vectorId;

    /** Description */
    private String description;

    /** Tags */
    private String tags;

    /** Download count */
    private Integer downloadCount;

    /** Created time */
    private java.time.LocalDateTime createdAt;

    /** Updated time */
    private java.time.LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    /** Get file path - returns filePath or path */
    public String getFilePath() {
        return filePath != null ? filePath : path;
    }
}
