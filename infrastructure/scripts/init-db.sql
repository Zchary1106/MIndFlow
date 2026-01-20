-- MindFlow Database Schema
-- Database: mindflow

CREATE DATABASE IF NOT EXISTS mindflow CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mindflow;

-- 1. User Management
CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL UNIQUE,
  `password` VARCHAR(255) NOT NULL COMMENT 'Encrypted password',
  `email` VARCHAR(100),
  `phone` VARCHAR(20),
  `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER, ADMIN, MANAGER',
  `status` TINYINT DEFAULT 1 COMMENT '0: disabled, 1: enabled',
  `avatar` VARCHAR(255),
  `last_login_time` DATETIME,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_username (`username`),
  INDEX idx_email (`email`),
  INDEX idx_status (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User information table';

-- 2. Document Management
CREATE TABLE IF NOT EXISTS `document` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `title` VARCHAR(255) NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `file_type` VARCHAR(50) COMMENT 'PDF, DOC, DOCX, TXT',
  `file_size` BIGINT COMMENT 'File size in bytes',
  `path` VARCHAR(500) NOT NULL COMMENT 'MinIO storage path',
  `uploader_id` BIGINT NOT NULL,
  `vector_status` VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, COMPLETED, FAILED',
  `vector_id` VARCHAR(100) COMMENT 'Milvus collection/entity ID',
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Document information table';

-- 3. Q&A History
CREATE TABLE IF NOT EXISTS `qa_history` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `question` TEXT NOT NULL,
  `answer` TEXT,
  `source_documents` JSON COMMENT 'Referenced document IDs and snippets',
  `model` VARCHAR(50) COMMENT 'claude, gpt-4, etc.',
  `tokens_used` INT,
  `response_time_ms` INT COMMENT 'Response time in milliseconds',
  `rating` TINYINT COMMENT 'User rating 1-5',
  `feedback` TEXT COMMENT 'User feedback',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_user_created (`user_id`, `created_at`),
  INDEX idx_model (`model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Q&A history table';

-- 4. Task Management
CREATE TABLE IF NOT EXISTS `task` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL,
  `description` TEXT,
  `type` VARCHAR(50) NOT NULL COMMENT 'SCHEDULED, WORKFLOW, AI_AUTOMATION',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, RUNNING, SUCCESS, FAILED, CANCELLED, PAUSED',
  `schedule` VARCHAR(100) COMMENT 'Cron expression for scheduled tasks',
  `config` JSON COMMENT 'Task configuration parameters',
  `priority` TINYINT DEFAULT 5 COMMENT '1-10, higher is more priority',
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Task management table';

-- 5. Task Execution Logs
CREATE TABLE IF NOT EXISTS `task_execution` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `task_id` BIGINT NOT NULL,
  `status` VARCHAR(20) NOT NULL COMMENT 'RUNNING, SUCCESS, FAILED',
  `start_time` DATETIME,
  `end_time` DATETIME,
  `duration_ms` INT COMMENT 'Execution duration in milliseconds',
  `result` TEXT COMMENT 'Execution result or output',
  `error_message` TEXT COMMENT 'Error message if failed',
  `stack_trace` TEXT COMMENT 'Stack trace for debugging',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`task_id`) REFERENCES `task`(`id`) ON DELETE CASCADE,
  INDEX idx_task_created (`task_id`, `created_at`),
  INDEX idx_status (`status`),
  INDEX idx_start_time (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Task execution log table';

-- 6. System Configuration
CREATE TABLE IF NOT EXISTS `system_config` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `config_key` VARCHAR(100) NOT NULL UNIQUE,
  `config_value` TEXT,
  `config_type` VARCHAR(20) DEFAULT 'STRING' COMMENT 'STRING, INT, BOOLEAN, JSON',
  `description` VARCHAR(255),
  `is_encrypted` TINYINT DEFAULT 0 COMMENT '0: no, 1: yes',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_config_key (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System configuration table';

-- 7. Audit Log
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT,
  `action` VARCHAR(50) NOT NULL COMMENT 'LOGIN, LOGOUT, CREATE, UPDATE, DELETE, etc.',
  `resource_type` VARCHAR(50) COMMENT 'DOCUMENT, TASK, USER, etc.',
  `resource_id` VARCHAR(100),
  `ip_address` VARCHAR(50),
  `user_agent` VARCHAR(255),
  `details` JSON COMMENT 'Additional details',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_id (`user_id`),
  INDEX idx_action (`action`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Audit log table';

-- Insert default admin user (password: admin123, BCrypt encoded, please change in production)
INSERT INTO `user` (`username`, `password`, `email`, `role`, `status`)
VALUES ('admin', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/X.Y2aH4zyQrXK9Wq.', 'admin@enterprise.com', 'ADMIN', 1);

-- Insert default system configurations
INSERT INTO `system_config` (`config_key`, `config_value`, `config_type`, `description`)
VALUES
  ('ai.model.default', 'claude', 'STRING', 'Default AI model for Q&A'),
  ('ai.model.max_tokens', '1000', 'INT', 'Maximum tokens for AI responses'),
  ('document.max_size', '52428800', 'INT', 'Maximum document size in bytes (50MB)'),
  ('task.max_concurrent', '10', 'INT', 'Maximum concurrent task executions'),
  ('cache.ttl.qa', '3600', 'INT', 'Q&A cache TTL in seconds');

-- Create Nacos config database
CREATE DATABASE IF NOT EXISTS nacos_config CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Create Quartz tables for task scheduling
CREATE TABLE IF NOT EXISTS QRTZ_JOB_DETAILS (
  SCHED_NAME VARCHAR(120) NOT NULL,
  JOB_NAME VARCHAR(200) NOT NULL,
  JOB_GROUP VARCHAR(200) NOT NULL,
  DESCRIPTION VARCHAR(250) NULL,
  JOB_CLASS_NAME VARCHAR(250) NOT NULL,
  IS_DURABLE VARCHAR(1) NOT NULL,
  IS_NONCONCURRENT VARCHAR(1) NOT NULL,
  IS_UPDATE_DATA VARCHAR(1) NOT NULL,
  REQUESTS_RECOVERY VARCHAR(1) NOT NULL,
  JOB_DATA BLOB NULL,
  PRIMARY KEY (SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS QRTZ_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL,
  TRIGGER_NAME VARCHAR(200) NOT NULL,
  TRIGGER_GROUP VARCHAR(200) NOT NULL,
  JOB_NAME VARCHAR(200) NOT NULL,
  JOB_GROUP VARCHAR(200) NOT NULL,
  DESCRIPTION VARCHAR(250) NULL,
  NEXT_FIRE_TIME BIGINT(13) NULL,
  PREV_FIRE_TIME BIGINT(13) NULL,
  PRIORITY INTEGER NULL,
  TRIGGER_STATE VARCHAR(16) NOT NULL,
  TRIGGER_TYPE VARCHAR(8) NOT NULL,
  START_TIME BIGINT(13) NOT NULL,
  END_TIME BIGINT(13) NULL,
  CALENDAR_NAME VARCHAR(200) NULL,
  MISFIRE_INSTR SMALLINT(2) NULL,
  JOB_DATA BLOB NULL,
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  FOREIGN KEY (SCHED_NAME, JOB_NAME, JOB_GROUP) REFERENCES QRTZ_JOB_DETAILS(SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS QRTZ_CRON_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL,
  TRIGGER_NAME VARCHAR(200) NOT NULL,
  TRIGGER_GROUP VARCHAR(200) NOT NULL,
  CRON_EXPRESSION VARCHAR(120) NOT NULL,
  TIME_ZONE_ID VARCHAR(80),
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) REFERENCES QRTZ_TRIGGERS(SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 8. Custom Agent Management
CREATE TABLE IF NOT EXISTS `custom_agent` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL COMMENT 'Agent name',
  `description` VARCHAR(500) COMMENT 'Agent description',
  `type` VARCHAR(50) DEFAULT 'custom' COMMENT 'Agent type',
  `system_prompt` TEXT NOT NULL COMMENT 'System prompt for the agent',
  `temperature` DOUBLE DEFAULT 0.7 COMMENT 'Temperature parameter (0-2)',
  `max_tokens` INT DEFAULT 2000 COMMENT 'Maximum tokens',
  `tools` JSON COMMENT 'Available tools (JSON array)',
  `knowledge_base_ids` JSON COMMENT 'Related knowledge base IDs (JSON array)',
  `welcome_message` VARCHAR(500) COMMENT 'Welcome message',
  `icon` VARCHAR(255) COMMENT 'Icon URL or name',
  `color` VARCHAR(20) COMMENT 'Theme color',
  `is_public` TINYINT DEFAULT 0 COMMENT '0: private, 1: public',
  `status` VARCHAR(20) DEFAULT 'active' COMMENT 'active, inactive',
  `creator_id` BIGINT NOT NULL COMMENT 'Creator user ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0 COMMENT 'Soft delete flag',
  FOREIGN KEY (`creator_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_creator (`creator_id`),
  INDEX idx_is_public (`is_public`),
  INDEX idx_status (`status`),
  INDEX idx_deleted (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Custom AI Agent table';

-- 9. Notification Management
CREATE TABLE IF NOT EXISTS `notification` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT 'Target user ID',
  `title` VARCHAR(255) NOT NULL COMMENT 'Notification title',
  `content` TEXT COMMENT 'Notification content',
  `type` VARCHAR(20) NOT NULL COMMENT 'info, warning, success, error',
  `category` VARCHAR(20) NOT NULL COMMENT 'system, task, ai, security',
  `is_read` TINYINT DEFAULT 0 COMMENT '0: unread, 1: read',
  `link` VARCHAR(500) COMMENT 'Related link',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_user_read (`user_id`, `is_read`),
  INDEX idx_user_created (`user_id`, `created_at`),
  INDEX idx_category (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User notification table';

-- Insert sample custom agent
INSERT INTO `custom_agent` (`name`, `description`, `type`, `system_prompt`, `temperature`, `max_tokens`, `tools`, `knowledge_base_ids`, `is_public`, `status`, `creator_id`)
VALUES ('客服助手', '专门处理客户咨询的智能助手', 'custom', '你是一个专业的客服助手，负责回答客户的问题。请保持友好、专业的态度。', 0.7, 2000, '["knowledge_search"]', '[]', 1, 'active', 1);

-- 10. Dead Letter Record Table
CREATE TABLE IF NOT EXISTS `dead_letter_record` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `original_exchange` VARCHAR(255) COMMENT 'Original exchange name',
  `original_routing_key` VARCHAR(255) COMMENT 'Original routing key',
  `original_queue` VARCHAR(255) COMMENT 'Original queue name',
  `message_body` TEXT COMMENT 'Message content (JSON)',
  `message_type` VARCHAR(100) COMMENT 'Message class name',
  `failure_reason` VARCHAR(500) COMMENT 'Reason for failure',
  `retry_count` INT DEFAULT 0 COMMENT 'Retry count before DLQ',
  `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING, RETRIED, IGNORED, RESOLVED',
  `error_stack` TEXT COMMENT 'Error stack trace',
  `handler_notes` TEXT COMMENT 'Handler comments',
  `handled_by` VARCHAR(100) COMMENT 'Who handled this',
  `handled_at` DATETIME COMMENT 'When it was handled',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_status (`status`),
  INDEX idx_original_queue (`original_queue`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Dead letter message record table';

-- 11. Role Table (RBAC)
CREATE TABLE IF NOT EXISTS `role` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `code` VARCHAR(50) NOT NULL UNIQUE COMMENT 'Role code',
  `name` VARCHAR(100) NOT NULL COMMENT 'Role display name',
  `description` VARCHAR(500) COMMENT 'Role description',
  `sort_order` INT DEFAULT 0 COMMENT 'Sort order',
  `enabled` TINYINT DEFAULT 1 COMMENT '0: disabled, 1: enabled',
  `built_in` TINYINT DEFAULT 0 COMMENT '0: custom, 1: built-in (cannot delete)',
  `data_scope` VARCHAR(20) DEFAULT 'SELF' COMMENT 'ALL, DEPT, SELF',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_code (`code`),
  INDEX idx_enabled (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Role table';

-- 12. Permission Table (RBAC)
CREATE TABLE IF NOT EXISTS `permission` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `code` VARCHAR(100) NOT NULL UNIQUE COMMENT 'Permission code (module:resource:action)',
  `name` VARCHAR(100) NOT NULL COMMENT 'Permission display name',
  `description` VARCHAR(500) COMMENT 'Permission description',
  `module` VARCHAR(50) COMMENT 'Module name',
  `type` VARCHAR(20) DEFAULT 'API' COMMENT 'MENU, BUTTON, API',
  `parent_id` BIGINT COMMENT 'Parent permission ID',
  `sort_order` INT DEFAULT 0 COMMENT 'Sort order',
  `enabled` TINYINT DEFAULT 1 COMMENT '0: disabled, 1: enabled',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_code (`code`),
  INDEX idx_module (`module`),
  INDEX idx_parent (`parent_id`),
  INDEX idx_enabled (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Permission table';

-- 13. Role-Permission Mapping Table (RBAC)
CREATE TABLE IF NOT EXISTS `role_permission` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `role_id` BIGINT NOT NULL,
  `permission_id` BIGINT NOT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`role_id`) REFERENCES `role`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`permission_id`) REFERENCES `permission`(`id`) ON DELETE CASCADE,
  UNIQUE INDEX uk_role_permission (`role_id`, `permission_id`),
  INDEX idx_role (`role_id`),
  INDEX idx_permission (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Role-Permission mapping table';

-- 14. User-Role Mapping Table (RBAC)
CREATE TABLE IF NOT EXISTS `user_role` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`role_id`) REFERENCES `role`(`id`) ON DELETE CASCADE,
  UNIQUE INDEX uk_user_role (`user_id`, `role_id`),
  INDEX idx_user (`user_id`),
  INDEX idx_role (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User-Role mapping table';

-- Insert built-in roles
INSERT INTO `role` (`code`, `name`, `description`, `sort_order`, `enabled`, `built_in`, `data_scope`) VALUES
('ADMIN', '超级管理员', '拥有所有权限', 1, 1, 1, 'ALL'),
('MANAGER', '管理员', '可以管理文档和任务', 2, 1, 1, 'DEPT'),
('USER', '普通用户', '可以查询和使用基本功能', 3, 1, 1, 'SELF'),
('GUEST', '访客', '只读权限', 4, 1, 1, 'SELF');

-- Insert built-in permissions
INSERT INTO `permission` (`code`, `name`, `description`, `module`, `type`, `sort_order`, `enabled`) VALUES
-- Document permissions
('document:view', '查看文档', '查看文档列表和详情', 'document', 'API', 1, 1),
('document:upload', '上传文档', '上传新文档', 'document', 'API', 2, 1),
('document:delete', '删除文档', '删除文档', 'document', 'API', 3, 1),
('document:manage', '管理文档', '管理所有文档', 'document', 'API', 4, 1),
-- QA permissions
('qa:query', '问答查询', '进行AI问答', 'qa', 'API', 10, 1),
('qa:history', '查看历史', '查看问答历史', 'qa', 'API', 11, 1),
-- Task permissions
('task:view', '查看任务', '查看任务列表', 'task', 'API', 20, 1),
('task:create', '创建任务', '创建新任务', 'task', 'API', 21, 1),
('task:execute', '执行任务', '手动执行任务', 'task', 'API', 22, 1),
('task:manage', '管理任务', '管理所有任务', 'task', 'API', 23, 1),
-- System permissions
('system:user:view', '查看用户', '查看用户列表', 'system', 'API', 30, 1),
('system:user:manage', '管理用户', '管理用户账户', 'system', 'API', 31, 1),
('system:role:manage', '管理角色', '管理角色权限', 'system', 'API', 32, 1),
('system:config:manage', '管理配置', '管理系统配置', 'system', 'API', 33, 1),
('system:log:view', '查看日志', '查看系统日志', 'system', 'API', 34, 1);

-- Assign permissions to roles
-- Admin gets all permissions (we'll use wildcard in code)
-- Manager role permissions
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 2, id FROM `permission` WHERE code IN (
  'document:view', 'document:upload', 'document:delete', 'document:manage',
  'qa:query', 'qa:history',
  'task:view', 'task:create', 'task:execute', 'task:manage'
);

-- User role permissions
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 3, id FROM `permission` WHERE code IN (
  'document:view', 'document:upload',
  'qa:query', 'qa:history',
  'task:view', 'task:create'
);

-- Guest role permissions
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT 4, id FROM `permission` WHERE code IN (
  'document:view',
  'qa:query', 'qa:history',
  'task:view'
);

-- Assign admin role to user 1
INSERT INTO `user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 15. Audit Log Table
CREATE TABLE IF NOT EXISTS `audit_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `trace_id` VARCHAR(32) COMMENT 'Trace ID for distributed tracing',
  `user_id` BIGINT COMMENT 'User ID',
  `username` VARCHAR(50) COMMENT 'Username',
  `module` VARCHAR(50) COMMENT 'Module name',
  `operation` VARCHAR(100) COMMENT 'Operation type',
  `business_type` VARCHAR(20) COMMENT 'Business type (QUERY, CREATE, UPDATE, DELETE)',
  `description` VARCHAR(500) COMMENT 'Operation description',
  `request_url` VARCHAR(500) COMMENT 'Request URL',
  `request_method` VARCHAR(10) COMMENT 'HTTP method',
  `target_method` VARCHAR(255) COMMENT 'Target class and method',
  `request_params` TEXT COMMENT 'Request parameters (JSON)',
  `response_result` TEXT COMMENT 'Response result (JSON)',
  `client_ip` VARCHAR(50) COMMENT 'Client IP address',
  `user_agent` VARCHAR(500) COMMENT 'User agent',
  `status` VARCHAR(20) DEFAULT 'SUCCESS' COMMENT 'SUCCESS, FAILURE',
  `error_message` VARCHAR(500) COMMENT 'Error message if failed',
  `execution_time` BIGINT COMMENT 'Execution time in ms',
  `operation_time` DATETIME COMMENT 'When operation was performed',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_id (`user_id`),
  INDEX idx_module (`module`),
  INDEX idx_operation (`operation`),
  INDEX idx_status (`status`),
  INDEX idx_operation_time (`operation_time`),
  INDEX idx_trace_id (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Operation audit log table';

-- 16. Dead Letter Messages Table
CREATE TABLE IF NOT EXISTS `dead_letter_messages` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `exchange_name` VARCHAR(255) COMMENT 'Original exchange name',
  `routing_key` VARCHAR(255) COMMENT 'Original routing key',
  `message_body` TEXT COMMENT 'Message content',
  `message_properties` TEXT COMMENT 'Message properties (JSON)',
  `error_message` VARCHAR(500) COMMENT 'Error message',
  `retry_count` INT DEFAULT 0 COMMENT 'Number of retries',
  `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING, PROCESSING, RESOLVED, IGNORED',
  `resolved_by` VARCHAR(50) COMMENT 'User who resolved the message',
  `resolved_at` DATETIME COMMENT 'When the message was resolved',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_exchange (`exchange_name`),
  INDEX idx_routing_key (`routing_key`),
  INDEX idx_status (`status`),
  INDEX idx_created_at (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Dead letter messages for manual review';

-- 17. Workflow Table
CREATE TABLE IF NOT EXISTS `workflow` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(255) NOT NULL COMMENT 'Workflow name',
  `description` TEXT COMMENT 'Workflow description',
  `icon` VARCHAR(100) COMMENT 'Workflow icon',
  `nodes` JSON COMMENT 'Workflow nodes (JSON)',
  `edges` JSON COMMENT 'Workflow edges (JSON)',
  `variables` JSON COMMENT 'Global variables (JSON)',
  `status` VARCHAR(20) DEFAULT 'draft' COMMENT 'draft, published, archived',
  `version` INT DEFAULT 1 COMMENT 'Version number',
  `creator_id` BIGINT NOT NULL COMMENT 'Creator user ID',
  `last_run_at` DATETIME COMMENT 'Last execution time',
  `run_count` INT DEFAULT 0 COMMENT 'Total execution count',
  `deleted` TINYINT DEFAULT 0 COMMENT 'Soft delete flag',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (`creator_id`) REFERENCES `user`(`id`) ON DELETE CASCADE,
  INDEX idx_creator (`creator_id`),
  INDEX idx_status (`status`),
  INDEX idx_deleted (`deleted`),
  INDEX idx_create_time (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Workflow definitions table';

-- 18. Workflow Execution Table
CREATE TABLE IF NOT EXISTS `workflow_execution` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `workflow_id` BIGINT NOT NULL COMMENT 'Workflow ID',
  `status` VARCHAR(20) DEFAULT 'pending' COMMENT 'pending, running, completed, failed, cancelled',
  `input_data` JSON COMMENT 'Input data (JSON)',
  `output_data` JSON COMMENT 'Output data (JSON)',
  `logs` JSON COMMENT 'Execution logs (JSON)',
  `error_message` VARCHAR(500) COMMENT 'Error message if failed',
  `started_at` DATETIME COMMENT 'Execution start time',
  `finished_at` DATETIME COMMENT 'Execution finish time',
  `duration` BIGINT COMMENT 'Duration in milliseconds',
  `executor_id` BIGINT COMMENT 'Executor user ID',
  `trigger_type` VARCHAR(20) DEFAULT 'manual' COMMENT 'manual, webhook, schedule',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (`workflow_id`) REFERENCES `workflow`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`executor_id`) REFERENCES `user`(`id`) ON DELETE SET NULL,
  INDEX idx_workflow (`workflow_id`),
  INDEX idx_status (`status`),
  INDEX idx_executor (`executor_id`),
  INDEX idx_started_at (`started_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Workflow execution records table';
