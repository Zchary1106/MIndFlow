-- =====================================================
-- V1.2.0__Add_Document_Chunks.sql
-- MindFlow - 添加文档分块表
-- =====================================================

-- 文档分块表（支持向量检索）
CREATE TABLE IF NOT EXISTS `document_chunk` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `document_id` BIGINT NOT NULL,
  `chunk_index` INT NOT NULL COMMENT '分块序号',
  `content` TEXT NOT NULL COMMENT '分块内容',
  `content_hash` VARCHAR(64) COMMENT '内容哈希（去重）',
  `token_count` INT COMMENT 'Token 数量',
  `vector_id` VARCHAR(100) COMMENT 'Milvus 向量 ID',
  `metadata` JSON COMMENT '元数据（页码、位置等）',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`document_id`) REFERENCES `document`(`id`) ON DELETE CASCADE,
  UNIQUE KEY uk_doc_chunk (`document_id`, `chunk_index`),
  INDEX idx_document_id (`document_id`),
  INDEX idx_vector_id (`vector_id`),
  INDEX idx_content_hash (`content_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档分块表';

-- 添加全文索引
ALTER TABLE `document_chunk` ADD FULLTEXT INDEX ft_content (`content`) WITH PARSER ngram;
