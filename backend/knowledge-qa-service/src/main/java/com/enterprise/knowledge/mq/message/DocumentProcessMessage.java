package com.enterprise.knowledge.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Document Processing Message
 * Sent when a document needs to be processed (text extraction, parsing)
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentProcessMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Document ID */
    private Long documentId;

    /** Document title */
    private String title;

    /** File path in MinIO */
    private String filePath;

    /** File type (PDF, DOC, TXT, etc.) */
    private String fileType;

    /** Uploader ID */
    private Long uploaderId;

    /** Processing type: EXTRACT_TEXT, PARSE_STRUCTURE, FULL */
    private String processingType;

    /** Message creation time */
    private LocalDateTime createdAt;

    /** Retry count */
    private Integer retryCount;

    public static DocumentProcessMessage create(Long documentId, String title, 
            String filePath, String fileType, Long uploaderId) {
        return DocumentProcessMessage.builder()
                .documentId(documentId)
                .title(title)
                .filePath(filePath)
                .fileType(fileType)
                .uploaderId(uploaderId)
                .processingType("FULL")
                .createdAt(LocalDateTime.now())
                .retryCount(0)
                .build();
    }
}
