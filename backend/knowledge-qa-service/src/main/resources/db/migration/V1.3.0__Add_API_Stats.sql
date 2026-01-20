-- =====================================================
-- V1.3.0__Add_API_Stats.sql
-- MindFlow - 添加 API 统计表
-- =====================================================

-- API 调用统计表
CREATE TABLE IF NOT EXISTS `api_stats` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `date` DATE NOT NULL COMMENT '统计日期',
  `hour` TINYINT COMMENT '小时（0-23），为空表示日统计',
  `endpoint` VARCHAR(200) NOT NULL COMMENT 'API 端点',
  `method` VARCHAR(10) NOT NULL COMMENT 'HTTP 方法',
  `total_requests` INT DEFAULT 0 COMMENT '总请求数',
  `success_count` INT DEFAULT 0 COMMENT '成功数',
  `error_count` INT DEFAULT 0 COMMENT '失败数',
  `avg_response_time_ms` DECIMAL(10,2) COMMENT '平均响应时间',
  `max_response_time_ms` INT COMMENT '最大响应时间',
  `min_response_time_ms` INT COMMENT '最小响应时间',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_stats (`date`, `hour`, `endpoint`, `method`),
  INDEX idx_date (`date`),
  INDEX idx_endpoint (`endpoint`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API 调用统计表';

-- AI 服务使用统计表
CREATE TABLE IF NOT EXISTS `ai_usage_stats` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `date` DATE NOT NULL COMMENT '统计日期',
  `user_id` BIGINT COMMENT '用户ID（为空表示总体统计）',
  `model` VARCHAR(50) NOT NULL COMMENT 'AI 模型',
  `request_count` INT DEFAULT 0 COMMENT '请求数',
  `total_input_tokens` BIGINT DEFAULT 0 COMMENT '输入 Token 总数',
  `total_output_tokens` BIGINT DEFAULT 0 COMMENT '输出 Token 总数',
  `total_cost_cents` INT DEFAULT 0 COMMENT '总费用（美分）',
  `avg_response_time_ms` DECIMAL(10,2) COMMENT '平均响应时间',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_usage (`date`, `user_id`, `model`),
  INDEX idx_date (`date`),
  INDEX idx_user (`user_id`),
  INDEX idx_model (`model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 使用统计表';
