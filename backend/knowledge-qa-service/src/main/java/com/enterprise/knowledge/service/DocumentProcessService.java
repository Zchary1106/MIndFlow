package com.enterprise.knowledge.service;

import com.enterprise.knowledge.domain.entity.Document;

/**
 * 文档处理服务接口
 * 
 * @author Enterprise AI Team
 */
public interface DocumentProcessService {

    /**
     * 处理文档：提取文本、分块、生成向量并存储
     * 
     * @param document 文档实体
     */
    void processDocument(Document document);

    /**
     * 处理文档：根据文档ID和文本内容进行分块、生成向量并存储
     * 
     * @param documentId 文档ID
     * @param textContent 文本内容
     */
    void processDocument(Long documentId, String textContent);

    /**
     * 重新处理文档
     * 
     * @param documentId 文档ID
     */
    void reprocessDocument(Long documentId);

    /**
     * 删除文档的向量数据
     * 
     * @param documentId 文档ID
     */
    void deleteDocumentVectors(Long documentId);
}
