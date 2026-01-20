package com.enterprise.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.common.redis.constant.CacheConstants;
import com.enterprise.common.redis.service.HotDataCacheService;
import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.config.MinIOConfig;
import com.enterprise.knowledge.domain.dto.DocumentUploadDTO;
import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.mq.producer.MessageProducer;
import com.enterprise.knowledge.service.DocumentService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.enterprise.knowledge.service.VectorStoreService;

import java.io.InputStream;
import java.util.UUID;

/**
 * Document Service Implementation
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentMapper documentMapper;
    private final MinioClient minioClient;
    private final MinIOConfig minioConfig;
    private final AIServiceClient aiServiceClient;
    private final MessageProducer messageProducer;
    private final HotDataCacheService hotDataCacheService;
    private final VectorStoreService vectorStoreService;

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.CACHE_DOCUMENT_LIST, allEntries = true)
    public Document uploadDocument(DocumentUploadDTO dto) {
        MultipartFile file = dto.getFile();

        try {
            // Validate file
            if (file.isEmpty()) {
                throw new BusinessException(400, "File is empty");
            }

            // Get file info
            String originalFilename = file.getOriginalFilename();
            String fileType = getFileExtension(originalFilename);
            long fileSize = file.getSize();

            // Generate unique file path
            String fileName = UUID.randomUUID().toString() + "." + fileType;
            String objectName = "documents/" + fileName;

            // Upload to MinIO
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(minioConfig.getBucketName())
                                .object(objectName)
                                .stream(inputStream, fileSize, -1)
                                .contentType(file.getContentType())
                                .build()
                );
            }

            // Create document record
            Document document = new Document();
            document.setTitle(dto.getTitle());
            document.setFileName(originalFilename);
            document.setFileType(fileType.toUpperCase());
            document.setFileSize(fileSize);
            document.setPath(objectName);
            document.setUploaderId(dto.getUploaderId());
            document.setDescription(dto.getDescription());
            document.setTags(dto.getTags());
            document.setVectorStatus("PENDING");
            document.setDownloadCount(0);

            documentMapper.insert(document);

            // Send message to RabbitMQ for async processing
            messageProducer.sendDocumentForProcessing(
                    document.getId(),
                    document.getTitle(),
                    objectName,
                    fileType.toUpperCase(),
                    dto.getUploaderId()
            );
            
            log.info("Document uploaded and queued for processing: id={}, title={}", 
                    document.getId(), document.getTitle());

            return document;

        } catch (Exception e) {
            log.error("Error uploading document: {}", e.getMessage(), e);
            throw new BusinessException(500, "Failed to upload document: " + e.getMessage());
        }
    }

    @Override
    public Page<Document> listDocuments(Long userId, int page, int size) {
        Page<Document> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<>();

        if (userId != null) {
            wrapper.eq(Document::getUploaderId, userId);
        }

        wrapper.orderByDesc(Document::getCreatedAt);

        return documentMapper.selectPage(pageParam, wrapper);
    }

    @Override
    @Transactional
    public void deleteDocument(Long id, Long userId) {
        Document document = documentMapper.selectById(id);

        if (document == null) {
            throw new BusinessException(404, "Document not found");
        }

        // Check ownership
        if (!document.getUploaderId().equals(userId)) {
            throw new BusinessException(403, "No permission to delete this document");
        }

        try {
            // Delete from MinIO
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(document.getPath())
                            .build()
            );

            // Delete from database
            documentMapper.deleteById(id);

            // Delete from Milvus vector database
            try {
                vectorStoreService.deleteByDocumentId(id);
                log.info("Vectors deleted for document: {}", id);
            } catch (Exception ve) {
                log.warn("Failed to delete vectors for document {}: {}", id, ve.getMessage());
                // Non-critical, continue with deletion
            }

        } catch (Exception e) {
            log.error("Error deleting document: {}", e.getMessage(), e);
            throw new BusinessException(500, "Failed to delete document");
        }
    }

    @Override
    public Document getById(Long id) {
        Document document = documentMapper.selectById(id);
        if (document == null) {
            throw new BusinessException(404, "Document not found");
        }
        return document;
    }

    /**
     * Extract text from document based on file type
     */
    private String extractText(MultipartFile file, String fileType) {
        try (InputStream inputStream = file.getInputStream()) {
            switch (fileType.toLowerCase()) {
                case "pdf":
                    return extractTextFromPDF(inputStream);
                case "doc":
                case "docx":
                    return extractTextFromWord(inputStream);
                case "txt":
                    return new String(inputStream.readAllBytes());
                default:
                    log.warn("Unsupported file type for text extraction: {}", fileType);
                    return "";
            }
        } catch (Exception e) {
            log.error("Error extracting text: {}", e.getMessage(), e);
            return "";
        }
    }

    /**
     * Extract text from PDF
     */
    private String extractTextFromPDF(InputStream inputStream) throws Exception {
        byte[] bytes = inputStream.readAllBytes();
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    /**
     * Extract text from Word document
     */
    private String extractTextFromWord(InputStream inputStream) throws Exception {
        try (XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    /**
     * Get file extension
     */
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    /**
     * Process vector embedding (async in production)
     */
    private void processVectorEmbedding(Long documentId, String textContent) {
        try {
            // Update status to PROCESSING
            Document document = new Document();
            document.setId(documentId);
            document.setVectorStatus("PROCESSING");
            documentMapper.updateById(document);

            // Get embedding from AI service
            float[] embedding = aiServiceClient.getEmbedding(textContent);

            if (embedding.length > 0) {
                // Store in Milvus vector database
                String chunkId = "chunk_" + documentId + "_0";
                vectorStoreService.storeVector(documentId, chunkId, textContent, embedding);
                log.info("Vector stored for document: {}", documentId);

                // Update status to COMPLETED
                document.setVectorStatus("COMPLETED");
                document.setVectorId(UUID.randomUUID().toString());
                documentMapper.updateById(document);

                log.info("Document {} embedding completed", documentId);
            } else {
                throw new Exception("Empty embedding returned");
            }

        } catch (Exception e) {
            log.error("Error processing vector embedding for document {}: {}",
                    documentId, e.getMessage(), e);

            // Update status to FAILED
            Document document = new Document();
            document.setId(documentId);
            document.setVectorStatus("FAILED");
            documentMapper.updateById(document);
        }
    }
}
