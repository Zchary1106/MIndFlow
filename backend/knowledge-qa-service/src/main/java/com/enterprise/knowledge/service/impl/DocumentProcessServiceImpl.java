package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.service.DocumentProcessService;
import com.enterprise.knowledge.service.VectorStoreService;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 文档处理服务实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentProcessServiceImpl implements DocumentProcessService {

    private final MinioClient minioClient;
    private final DocumentMapper documentMapper;
    private final VectorStoreService vectorStoreService;
    private final AIServiceClient aiServiceClient;

    @Value("${minio.bucket-name:documents}")
    private String bucketName;

    /**
     * 文本分块大小（字符数）
     */
    private static final int CHUNK_SIZE = 1000;

    /**
     * 分块重叠大小
     */
    private static final int CHUNK_OVERLAP = 200;

    @Override
    @Async
    public void processDocument(Document document) {
        log.info("Starting to process document: {} (ID: {})", document.getFileName(), document.getId());
        
        try {
            // 1. 更新状态为处理中
            updateDocumentStatus(document.getId(), "PROCESSING", null);

            // 2. 从 MinIO 获取文件
            String content = extractTextFromMinIO(document.getFilePath(), document.getFileType());
            if (content == null || content.trim().isEmpty()) {
                updateDocumentStatus(document.getId(), "FAILED", "无法提取文本内容");
                return;
            }
            log.info("Extracted {} characters from document {}", content.length(), document.getId());

            // 3. 文本分块
            List<String> chunks = splitTextIntoChunks(content);
            log.info("Split document {} into {} chunks", document.getId(), chunks.size());

            // 4. 生成向量
            List<float[]> embeddings = new ArrayList<>();
            for (String chunk : chunks) {
                try {
                    float[] embedding = aiServiceClient.getEmbedding(chunk);
                    embeddings.add(embedding);
                } catch (Exception e) {
                    log.warn("Failed to get embedding for chunk, using zero vector: {}", e.getMessage());
                    // 使用零向量作为备选
                    embeddings.add(new float[1536]);
                }
            }

            // 5. 存储向量
            vectorStoreService.storeVectorsBatch(document.getId(), chunks, embeddings);

            // 6. 更新状态为完成
            updateDocumentStatus(document.getId(), "COMPLETED", null);
            log.info("Successfully processed document: {} with {} vectors", document.getId(), chunks.size());

        } catch (Exception e) {
            log.error("Failed to process document {}: {}", document.getId(), e.getMessage(), e);
            updateDocumentStatus(document.getId(), "FAILED", e.getMessage());
        }
    }

    @Override
    @Async
    public void processDocument(Long documentId, String textContent) {
        log.info("Processing document with provided text: documentId={}, textLength={}", 
                documentId, textContent.length());
        
        try {
            // 1. 更新状态为处理中
            updateDocumentStatus(documentId, "PROCESSING", null);

            // 2. 文本分块
            List<String> chunks = splitTextIntoChunks(textContent);
            log.info("Split document {} into {} chunks", documentId, chunks.size());

            // 3. 生成向量
            List<float[]> embeddings = new ArrayList<>();
            for (String chunk : chunks) {
                try {
                    float[] embedding = aiServiceClient.getEmbedding(chunk);
                    embeddings.add(embedding);
                } catch (Exception e) {
                    log.warn("Failed to get embedding for chunk, using zero vector: {}", e.getMessage());
                    embeddings.add(new float[1536]);
                }
            }

            // 4. 存储向量
            vectorStoreService.storeVectorsBatch(documentId, chunks, embeddings);

            // 5. 更新状态为完成
            updateDocumentStatus(documentId, "COMPLETED", null);
            log.info("Successfully processed document: {} with {} vectors", documentId, chunks.size());

        } catch (Exception e) {
            log.error("Failed to process document {}: {}", documentId, e.getMessage(), e);
            updateDocumentStatus(documentId, "FAILED", e.getMessage());
        }
    }

    @Override
    public void reprocessDocument(Long documentId) {
        Document document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new RuntimeException("Document not found: " + documentId);
        }

        // 先删除旧的向量
        vectorStoreService.deleteByDocumentId(documentId);

        // 重新处理
        processDocument(document);
    }

    @Override
    public void deleteDocumentVectors(Long documentId) {
        vectorStoreService.deleteByDocumentId(documentId);
        log.info("Deleted vectors for document: {}", documentId);
    }

    /**
     * 从 MinIO 提取文本
     */
    private String extractTextFromMinIO(String filePath, String fileType) {
        try {
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .build()
            );

            return extractText(inputStream, fileType);
        } catch (Exception e) {
            log.error("Failed to get file from MinIO: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 根据文件类型提取文本
     */
    private String extractText(InputStream inputStream, String fileType) {
        try {
            String type = fileType.toLowerCase();
            
            if (type.contains("pdf")) {
                return extractPdfText(inputStream);
            } else if (type.contains("word") || type.contains("docx")) {
                return extractWordText(inputStream);
            } else if (type.contains("text") || type.contains("txt") || type.contains("markdown") || type.contains("md")) {
                return extractPlainText(inputStream);
            } else {
                log.warn("Unsupported file type: {}, trying as plain text", fileType);
                return extractPlainText(inputStream);
            }
        } catch (Exception e) {
            log.error("Failed to extract text: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 提取 PDF 文本
     */
    private String extractPdfText(InputStream inputStream) throws Exception {
        try (PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    /**
     * 提取 Word 文本
     */
    private String extractWordText(InputStream inputStream) throws Exception {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder text = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                text.append(paragraph.getText()).append("\n");
            }
            return text.toString();
        }
    }

    /**
     * 提取纯文本
     */
    private String extractPlainText(InputStream inputStream) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }

    /**
     * 文本分块
     */
    private List<String> splitTextIntoChunks(String text) {
        List<String> chunks = new ArrayList<>();
        
        if (text.length() <= CHUNK_SIZE) {
            chunks.add(text);
            return chunks;
        }

        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + CHUNK_SIZE, text.length());
            
            // 尝试在句子边界分割
            if (end < text.length()) {
                int lastPeriod = text.lastIndexOf('。', end);
                int lastNewline = text.lastIndexOf('\n', end);
                int lastSpace = text.lastIndexOf(' ', end);
                
                int breakPoint = Math.max(Math.max(lastPeriod, lastNewline), lastSpace);
                if (breakPoint > start + CHUNK_SIZE / 2) {
                    end = breakPoint + 1;
                }
            }

            String chunk = text.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            // 下一块开始位置（考虑重叠）
            start = end - CHUNK_OVERLAP;
            if (start < 0) start = 0;
            if (start >= text.length()) break;
        }

        return chunks;
    }

    /**
     * 更新文档状态
     */
    private void updateDocumentStatus(Long documentId, String status, String errorMessage) {
        Document document = new Document();
        document.setId(documentId);
        document.setStatus(status);
        document.setUpdatedAt(LocalDateTime.now());
        
        if ("FAILED".equals(status) && errorMessage != null) {
            // 可以存储错误信息到扩展字段
            log.error("Document {} processing failed: {}", documentId, errorMessage);
        }
        
        documentMapper.updateById(document);
    }
}
