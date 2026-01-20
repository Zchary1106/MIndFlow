package com.enterprise.scheduler.client.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 文档 DTO
 */
@Data
public class DocumentDTO {
    
    /**
     * 文档 ID
     */
    private Long id;
    
    /**
     * 文档名称
     */
    private String name;
    
    /**
     * 文档类型
     */
    private String type;
    
    /**
     * 文件大小（字节）
     */
    private Long size;
    
    /**
     * 文档状态
     */
    private String status;
    
    /**
     * 所属知识库 ID
     */
    private Long knowledgeBaseId;
    
    /**
     * 上传者 ID
     */
    private Long uploaderId;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
    
    /**
     * 向量化状态
     */
    private String embeddingStatus;
    
    /**
     * 分块数量
     */
    private Integer chunkCount;
}
