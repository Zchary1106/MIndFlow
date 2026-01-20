package com.enterprise.knowledge.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.knowledge.domain.dto.DocumentUploadDTO;
import com.enterprise.knowledge.domain.entity.Document;

/**
 * Document Service
 */
public interface DocumentService {

    /**
     * Upload document
     */
    Document uploadDocument(DocumentUploadDTO dto);

    /**
     * List documents by user
     */
    Page<Document> listDocuments(Long userId, int page, int size);

    /**
     * Delete document
     */
    void deleteDocument(Long id, Long userId);

    /**
     * Get document by ID
     */
    Document getById(Long id);
}
