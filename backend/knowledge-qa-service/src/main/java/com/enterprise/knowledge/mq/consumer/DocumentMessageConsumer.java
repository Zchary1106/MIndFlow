package com.enterprise.knowledge.mq.consumer;

import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.mq.config.RabbitMQConfig;
import com.enterprise.knowledge.mq.message.DocumentProcessMessage;
import com.enterprise.knowledge.mq.message.DocumentVectorMessage;
import com.enterprise.knowledge.mq.producer.MessageProducer;
import com.enterprise.knowledge.service.DocumentExtractService;
import com.enterprise.knowledge.service.DocumentProcessService;
import com.enterprise.knowledge.service.VectorStoreService;
import com.rabbitmq.client.Channel;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * Document Message Consumer
 * Handles document processing and vectorization messages
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentMessageConsumer {

    private final DocumentMapper documentMapper;
    private final MessageProducer messageProducer;
    private final MinioClient minioClient;
    private final DocumentExtractService documentExtractService;
    private final DocumentProcessService documentProcessService;
    private final VectorStoreService vectorStoreService;

    @Value("${minio.bucketName:enterprise-ai}")
    private String bucketName;

    private static final int MAX_RETRY_COUNT = 3;

    /**
     * Process document text extraction
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_DOCUMENT_PROCESS)
    public void handleDocumentProcess(DocumentProcessMessage message, 
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        
        log.info("Received document process message: documentId={}", message.getDocumentId());
        
        try {
            // Update document status to PROCESSING
            updateDocumentStatus(message.getDocumentId(), "PROCESSING");
            
            // Extract text from document
            String textContent = extractTextFromDocument(message);
            
            if (textContent != null && !textContent.isEmpty()) {
                // Send message for vectorization
                DocumentVectorMessage vectorMessage = DocumentVectorMessage.create(
                        message.getDocumentId(),
                        message.getTitle(),
                        textContent
                );
                messageProducer.sendDocumentVectorMessage(vectorMessage);
                
                log.info("Document text extracted successfully: documentId={}, textLength={}", 
                        message.getDocumentId(), textContent.length());
            } else {
                log.warn("No text extracted from document: documentId={}", message.getDocumentId());
                updateDocumentStatus(message.getDocumentId(), "FAILED");
            }
            
            // Acknowledge message
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Error processing document: documentId={}, error={}", 
                    message.getDocumentId(), e.getMessage(), e);
            
            handleProcessingError(message, channel, deliveryTag, e);
        }
    }

    /**
     * Process document vectorization
     */
    @RabbitListener(queues = RabbitMQConfig.QUEUE_DOCUMENT_VECTOR)
    public void handleDocumentVector(DocumentVectorMessage message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        
        log.info("Received document vector message: documentId={}", message.getDocumentId());
        
        try {
            // Generate embeddings and store in Milvus
            boolean success = generateAndStoreEmbeddings(message);
            
            if (success) {
                // Update document status to COMPLETED
                updateDocumentStatus(message.getDocumentId(), "COMPLETED");
                
                // Send notification to user
                Document document = documentMapper.selectById(message.getDocumentId());
                if (document != null) {
                    messageProducer.notifyDocumentReady(
                            document.getUploaderId(),
                            document.getId(),
                            document.getTitle()
                    );
                }
                
                log.info("Document vectorization completed: documentId={}", message.getDocumentId());
            } else {
                updateDocumentStatus(message.getDocumentId(), "FAILED");
            }
            
            // Acknowledge message
            channel.basicAck(deliveryTag, false);
            
        } catch (Exception e) {
            log.error("Error vectorizing document: documentId={}, error={}", 
                    message.getDocumentId(), e.getMessage(), e);
            
            handleVectorError(message, channel, deliveryTag, e);
        }
    }

    /**
     * Extract text content from document using PDFBox/POI
     */
    private String extractTextFromDocument(DocumentProcessMessage message) {
        log.info("Extracting text from document: fileType={}, filePath={}", 
                message.getFileType(), message.getFilePath());
        
        try {
            // Download file from MinIO
            String objectName = message.getFilePath();
            // 去除可能的前缀路径
            if (objectName.startsWith("/")) {
                objectName = objectName.substring(1);
            }
            
            try (InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build())) {
                
                // Extract text using DocumentExtractService
                DocumentExtractService.ExtractionResult result = 
                        documentExtractService.extractWithDetails(
                                inputStream, 
                                message.getTitle(), 
                                message.getFileType()
                        );
                
                if (result.success()) {
                    log.info("Text extraction successful: documentId={}, chars={}, pages={}, extractor={}",
                            message.getDocumentId(), result.charCount(), result.pageCount(), result.extractorUsed());
                    return result.text();
                } else {
                    log.error("Text extraction failed: documentId={}, error={}",
                            message.getDocumentId(), result.errorMessage());
                    return null;
                }
            }
        } catch (Exception e) {
            log.error("Failed to extract text from document: documentId={}, error={}",
                    message.getDocumentId(), e.getMessage(), e);
            return null;
        }
    }

    /**
     * Generate embeddings and store in vector database
     */
    private boolean generateAndStoreEmbeddings(DocumentVectorMessage message) {
        log.info("Generating embeddings for document: documentId={}, textLength={}", 
                message.getDocumentId(), message.getTextContent().length());
        
        try {
            // Use DocumentProcessService to chunk and vectorize
            documentProcessService.processDocument(
                    message.getDocumentId(),
                    message.getTextContent()
            );
            
            log.info("Embeddings generated and stored successfully: documentId={}", 
                    message.getDocumentId());
            return true;
            
        } catch (Exception e) {
            log.error("Failed to generate embeddings: documentId={}, error={}",
                    message.getDocumentId(), e.getMessage(), e);
            return false;
        }
    }

    /**
     * Update document vector status
     */
    private void updateDocumentStatus(Long documentId, String status) {
        Document document = documentMapper.selectById(documentId);
        if (document != null) {
            document.setVectorStatus(status);
            documentMapper.updateById(document);
            log.debug("Updated document status: documentId={}, status={}", documentId, status);
        }
    }

    /**
     * Handle processing error with retry logic
     */
    private void handleProcessingError(DocumentProcessMessage message, 
            Channel channel, long deliveryTag, Exception e) {
        try {
            if (message.getRetryCount() < MAX_RETRY_COUNT) {
                // Retry: reject and requeue
                log.info("Retrying document process: documentId={}, retryCount={}", 
                        message.getDocumentId(), message.getRetryCount() + 1);
                message.setRetryCount(message.getRetryCount() + 1);
                channel.basicNack(deliveryTag, false, true);
            } else {
                // Max retries reached: send to dead letter queue
                log.error("Max retries reached for document: documentId={}", message.getDocumentId());
                updateDocumentStatus(message.getDocumentId(), "FAILED");
                channel.basicNack(deliveryTag, false, false);
            }
        } catch (Exception ex) {
            log.error("Error handling processing error", ex);
        }
    }

    /**
     * Handle vector error with retry logic
     */
    private void handleVectorError(DocumentVectorMessage message,
            Channel channel, long deliveryTag, Exception e) {
        try {
            if (message.getRetryCount() < MAX_RETRY_COUNT) {
                log.info("Retrying document vectorization: documentId={}, retryCount={}", 
                        message.getDocumentId(), message.getRetryCount() + 1);
                message.setRetryCount(message.getRetryCount() + 1);
                channel.basicNack(deliveryTag, false, true);
            } else {
                log.error("Max retries reached for vectorization: documentId={}", message.getDocumentId());
                updateDocumentStatus(message.getDocumentId(), "FAILED");
                channel.basicNack(deliveryTag, false, false);
            }
        } catch (Exception ex) {
            log.error("Error handling vector error", ex);
        }
    }
}
