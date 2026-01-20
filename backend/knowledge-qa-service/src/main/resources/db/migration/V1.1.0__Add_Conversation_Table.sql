-- =====================================================
-- V1.1.0__Add_Conversation_Table.sql
-- MindFlow - 添加会话表
-- =====================================================

-- 会话管理表（支持多轮对话）
CREATE TABLE IF NOT EXISTS `conversation` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `conversation_id` VARCHAR(64) NOT NULL UNIQUE COMMENT '会话唯一标识',
  `user_id` BIGINT NOT NULL,
  `title` VARCHAR(255) COMMENT '会话标题（第一个问题的摘要）',
  `message_count` INT DEFAULT 0 COMMENT '消息数量',
  `last_message_at` DATETIME COMMENT '最后消息时间',
  `status` VARCHAR(20) DEFAULT 'ACTIVE' COMMENT 'ACTIVE, ARCHIVED, DELETED',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_user_id (`user_id`),
  INDEX idx_conversation_id (`conversation_id`),
  INDEX idx_status (`status`),
  INDEX idx_last_message (`last_message_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话管理表';

-- 为 qa_history 添加会话列
ALTER TABLE `qa_history` 
  ADD COLUMN `conversation_id` VARCHAR(64) NULL COMMENT '会话ID';

-- 为 qa_history 添加会话外键
ALTER TABLE `qa_history` 
  ADD CONSTRAINT fk_qa_conversation 
  FOREIGN KEY (`conversation_id`) 
  REFERENCES `conversation`(`conversation_id`) 
  ON DELETE SET NULL;
