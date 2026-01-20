package com.enterprise.knowledge.mq.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Document Vectorization Message
 * Sent when document text needs to be converted to vector embeddings
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentVectorMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Document ID */
    private Long documentId;

    /** Document title */
    private String title;

    /** Extracted text content */
    private String textContent;

    /** Text chunks (if pre-chunked) */
    private String[] textChunks;

    /** Embedding model to use */
    private String embeddingModel;

    /** Target vector collection name */
    private String collectionName;

    /** Message creation time */
    private LocalDateTime createdAt;

    /** Retry count */
    private Integer retryCount;

    public static DocumentVectorMessage create(Long documentId, String title, String textContent) {
        return DocumentVectorMessage.builder()
                .documentId(documentId)
                .title(title)
                .textContent(textContent)
                .embeddingModel("all-MiniLM-L6-v2")
                .collectionName("document_embeddings")
                .createdAt(LocalDateTime.now())
                .retryCount(0)
                .build();
    }
}
