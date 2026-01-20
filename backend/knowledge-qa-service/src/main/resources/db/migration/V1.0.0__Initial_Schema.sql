-- =====================================================
-- V1.0.0__Initial_Schema.sql
-- MindFlow - 初始数据库架构
-- =====================================================

-- 1. 用户管理表
CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL UNIQUE,
  `password` VARCHAR(255) NOT NULL COMMENT '加密密码',
  `email` VARCHAR(100),
  `phone` VARCHAR(20),
  `nickname` VARCHAR(50),
  `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER, ADMIN, MANAGER',
  `status` TINYINT DEFAULT 1 COMMENT '0: 禁用, 1: 启用',
  `avatar` VARCHAR(255),
  `last_login_time` DATETIME,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_username (`username`),
  INDEX idx_email (`email`),
  INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- 2. 文档管理表
CREATE TABLE IF NOT EXISTS `document` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `title` VARCHAR(255) NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `file_type` VARCHAR(50) COMMENT 'PDF, DOC, DOCX, TXT, MD',
  `file_size` BIGINT COMMENT '文件大小（字节）',
  `path` VARCHAR(500) NOT NULL COMMENT 'MinIO 存储路径',
  `uploader_id` BIGINT NOT NULL,
  `vector_status` VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, COMPLETED, FAILED',
  `vector_id` VARCHAR(100) COMMENT 'Milvus collection/entity ID',
  `chunk_count` INT DEFAULT 0 COMMENT '文档分块数',
  `description` TEXT,
  `tags` VARCHAR(500),
  `download_count` INT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (`uploader_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_uploader (`uploader_id`),
  INDEX idx_vector_status (`vector_status`),
  INDEX idx_file_type (`file_type`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档信息表';

-- 3. 问答历史表
CREATE TABLE IF NOT EXISTS `qa_history` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `conversation_id` VARCHAR(64) COMMENT '会话ID（多轮对话）',
  `question` TEXT NOT NULL,
  `answer` TEXT,
  `source_documents` JSON COMMENT '引用的文档ID和片段',
  `model` VARCHAR(50) COMMENT 'claude, gpt-4, etc.',
  `tokens_used` INT,
  `response_time_ms` INT COMMENT '响应时间（毫秒）',
  `rating` TINYINT COMMENT '用户评分 1-5',
  `feedback` TEXT COMMENT '用户反馈',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_user_created (`user_id`, `created_at`),
  INDEX idx_conversation (`conversation_id`),
  INDEX idx_model (`model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='问答历史表';

-- 4. 任务管理表
CREATE TABLE IF NOT EXISTS `task` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL,
  `description` TEXT,
  `type` VARCHAR(50) NOT NULL COMMENT 'SCHEDULED, IMMEDIATE, WORKFLOW, AI_AUTOMATION',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, RUNNING, SUCCESS, FAILED, CANCELLED, PAUSED',
  `schedule` VARCHAR(100) COMMENT 'Cron 表达式',
  `config` JSON COMMENT '任务配置参数',
  `priority` TINYINT DEFAULT 5 COMMENT '优先级 1-10',
  `retry_count` INT DEFAULT 0,
  `max_retries` INT DEFAULT 3,
  `creator_id` BIGINT NOT NULL,
  `last_execution_time` DATETIME,
  `next_execution_time` DATETIME,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (`creator_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_type_status (`type`, `status`),
  INDEX idx_creator (`creator_id`),
  INDEX idx_next_execution (`next_execution_time`),
  INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务管理表';

-- 5. 任务执行日志表
CREATE TABLE IF NOT EXISTS `task_execution` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `task_id` BIGINT NOT NULL,
  `status` VARCHAR(20) NOT NULL COMMENT 'RUNNING, SUCCESS, FAILED',
  `start_time` DATETIME,
  `end_time` DATETIME,
  `duration_ms` INT COMMENT '执行时长（毫秒）',
  `result` TEXT COMMENT '执行结果',
  `error_message` TEXT COMMENT '错误信息',
  `stack_trace` TEXT COMMENT '堆栈跟踪',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`task_id`) REFERENCES `task`(`id`) ON DELETE CASCADE,
  INDEX idx_task_created (`task_id`, `created_at`),
  INDEX idx_status (`status`),
  INDEX idx_start_time (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务执行日志表';

-- 6. 系统配置表
CREATE TABLE IF NOT EXISTS `system_config` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `config_key` VARCHAR(100) NOT NULL UNIQUE,
  `config_value` TEXT,
  `config_type` VARCHAR(20) DEFAULT 'STRING' COMMENT 'STRING, INT, BOOLEAN, JSON',
  `description` VARCHAR(255),
  `is_encrypted` TINYINT DEFAULT 0 COMMENT '0: 否, 1: 是',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_config_key (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

-- 7. 审计日志表
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT,
  `username` VARCHAR(50),
  `action` VARCHAR(50) NOT NULL COMMENT 'LOGIN, LOGOUT, CREATE, UPDATE, DELETE, etc.',
  `resource_type` VARCHAR(50) COMMENT 'DOCUMENT, TASK, USER, etc.',
  `resource_id` VARCHAR(100),
  `ip_address` VARCHAR(50),
  `user_agent` VARCHAR(500),
  `details` JSON COMMENT '详细信息',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_id (`user_id`),
  INDEX idx_action (`action`),
  INDEX idx_resource (`resource_type`, `resource_id`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审计日志表';
