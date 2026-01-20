package com.enterprise.knowledge.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.common.core.domain.Result;
import com.enterprise.common.core.ratelimit.RateLimit;
import com.enterprise.common.core.ratelimit.RateLimit.LimitType;
import com.enterprise.common.security.annotation.AuditLog;
import com.enterprise.common.security.annotation.RequirePermission;
import com.enterprise.common.security.domain.Permission;
import com.enterprise.knowledge.domain.dto.DocumentUploadDTO;
import com.enterprise.knowledge.domain.entity.Document;
import com.enterprise.knowledge.domain.vo.DocumentVO;
import com.enterprise.knowledge.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Document Management Controller
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Document Management", description = "Document upload, query, and management APIs")
public class DocumentController {

    private final DocumentService documentService;

    /**
     * Upload document
     * 限流：每用户每分钟最多 5 次上传（防止滥用存储）
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload document", description = "Upload a document file for knowledge base")
    @RequirePermission(Permission.DOC_UPLOAD)
    @AuditLog(module = "Document", operation = "Upload", businessType = AuditLog.BusinessType.CREATE,
              description = "上传文档: #{#title}")
    @RateLimit(limit = 5, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.USER,
               message = "上传过于频繁，请稍后再试")
    public Result<DocumentVO> uploadDocument(
            @Parameter(description = "Document title") @RequestParam("title") String title,
            @Parameter(description = "Document file") @RequestParam("file") MultipartFile file,
            @Parameter(description = "Description") @RequestParam(value = "description", required = false) String description,
            @Parameter(description = "Tags") @RequestParam(value = "tags", required = false) String tags,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Uploading document: title={}, fileName={}, size={}", 
                title, file.getOriginalFilename(), file.getSize());
        
        DocumentUploadDTO dto = new DocumentUploadDTO();
        dto.setTitle(title);
        dto.setFile(file);
        dto.setDescription(description);
        dto.setTags(tags);
        dto.setUploaderId(userId != null ? userId : 1L);
        
        Document document = documentService.uploadDocument(dto);
        return Result.success(convertToVO(document));
    }

    /**
     * Get document list with pagination
     */
    @GetMapping
    @Operation(summary = "Get document list", description = "Get paginated document list")
    @RequirePermission(Permission.DOC_VIEW)
    public Result<Map<String, Object>> listDocuments(
            @Parameter(description = "Page number") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "File type filter") @RequestParam(required = false) String fileType,
            @Parameter(description = "Vector status filter") @RequestParam(required = false) String vectorStatus,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Listing documents: page={}, size={}, userId={}", page, size, userId);
        
        Page<Document> pageResult = documentService.listDocuments(userId, page, size);
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords().stream().map(this::convertToVO).toList());
        result.put("total", pageResult.getTotal());
        result.put("page", page);
        result.put("size", size);
        result.put("pages", pageResult.getPages());
        
        return Result.success(result);
    }

    /**
     * Get document by ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get document by ID", description = "Get document details by ID")
    @RequirePermission(Permission.DOC_VIEW)
    public Result<DocumentVO> getDocument(
            @Parameter(description = "Document ID") @PathVariable Long id) {
        
        log.info("Getting document: id={}", id);
        Document document = documentService.getById(id);
        if (document == null) {
            return Result.error("Document not found");
        }
        return Result.success(convertToVO(document));
    }

    /**
     * Delete document
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete document", description = "Delete document by ID")
    @RequirePermission(Permission.DOC_DELETE)
    @AuditLog(module = "Document", operation = "Delete", businessType = AuditLog.BusinessType.DELETE,
              description = "删除文档: ID=#{#id}")
    public Result<Void> deleteDocument(
            @Parameter(description = "Document ID") @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Deleting document: id={}, userId={}", id, userId);
        documentService.deleteDocument(id, userId);
        return Result.success();
    }

    /**
     * Batch delete documents
     */
    @DeleteMapping("/batch")
    @Operation(summary = "Batch delete documents", description = "Delete multiple documents by IDs")
    @RequirePermission(Permission.DOC_MANAGE)
    @AuditLog(module = "Document", operation = "BatchDelete", businessType = AuditLog.BusinessType.DELETE,
              description = "批量删除文档")
    public Result<Void> batchDeleteDocuments(
            @Parameter(description = "Document IDs") @RequestBody List<Long> ids,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Batch deleting documents: ids={}, userId={}", ids, userId);
        for (Long id : ids) {
            try {
                documentService.deleteDocument(id, userId);
            } catch (Exception e) {
                log.warn("Failed to delete document: id={}, error={}", id, e.getMessage());
            }
        }
        return Result.success();
    }

    /**
     * Re-process document vectors
     */
    @PostMapping("/{id}/reprocess")
    @Operation(summary = "Reprocess document", description = "Re-process document for vector embedding")
    public Result<DocumentVO> reprocessDocument(
            @Parameter(description = "Document ID") @PathVariable Long id) {
        
        log.info("Reprocessing document: id={}", id);
        // TODO: Implement reprocess logic
        Document document = documentService.getById(id);
        if (document == null) {
            return Result.error("Document not found");
        }
        return Result.success(convertToVO(document));
    }

    /**
     * Get document statistics
     */
    @GetMapping("/stats")
    @Operation(summary = "Get document statistics", description = "Get document statistics")
    public Result<Map<String, Object>> getDocumentStats(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        
        log.info("Getting document stats: userId={}", userId);
        
        // TODO: Implement actual statistics
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDocuments", 0);
        stats.put("totalSize", 0L);
        stats.put("processedCount", 0);
        stats.put("pendingCount", 0);
        stats.put("failedCount", 0);
        
        return Result.success(stats);
    }

    /**
     * Convert Document entity to VO
     */
    private DocumentVO convertToVO(Document document) {
        if (document == null) {
            return null;
        }
        return DocumentVO.builder()
                .id(document.getId())
                .title(document.getTitle())
                .fileName(document.getFileName())
                .fileType(document.getFileType())
                .fileSize(document.getFileSize())
                .path(document.getPath())
                .uploaderId(document.getUploaderId())
                .vectorStatus(document.getVectorStatus())
                .description(document.getDescription())
                .tags(document.getTags())
                .downloadCount(document.getDownloadCount())
                .createdAt(document.getCreateTime())
                .updatedAt(document.getUpdateTime())
                .build();
    }
}
