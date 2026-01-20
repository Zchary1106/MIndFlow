-- =====================================================
-- V1.0.1__Initial_Data.sql
-- MindFlow - 初始数据
-- =====================================================

-- 插入默认管理员用户 (密码: admin123, BCrypt 加密)
INSERT INTO `user` (`username`, `password`, `email`, `role`, `status`)
VALUES ('admin', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/X.Y2aH4zyQrXK9Wq.', 'admin@enterprise.com', 'ADMIN', 1)
ON DUPLICATE KEY UPDATE `updated_at` = CURRENT_TIMESTAMP;

-- 插入默认系统配置
INSERT INTO `system_config` (`config_key`, `config_value`, `config_type`, `description`)
VALUES
  ('ai.model.default', 'claude-3-sonnet', 'STRING', '默认 AI 模型'),
  ('ai.model.max_tokens', '4096', 'INT', 'AI 响应最大 Token 数'),
  ('ai.model.temperature', '0.7', 'STRING', 'AI 生成温度'),
  ('document.max_size_bytes', '52428800', 'INT', '文档最大大小（50MB）'),
  ('document.allowed_types', '["pdf","doc","docx","txt","md","xls","xlsx"]', 'JSON', '允许的文档类型'),
  ('task.max_concurrent', '10', 'INT', '最大并发任务数'),
  ('task.default_timeout_ms', '300000', 'INT', '任务默认超时时间（5分钟）'),
  ('cache.ttl.qa_seconds', '3600', 'INT', '问答缓存 TTL（秒）'),
  ('cache.ttl.document_seconds', '86400', 'INT', '文档缓存 TTL（秒）'),
  ('rate_limit.requests_per_minute', '100', 'INT', '每分钟请求限制'),
  ('vector.search_top_k', '5', 'INT', '向量搜索返回数量'),
  ('vector.similarity_threshold', '0.7', 'STRING', '相似度阈值')
ON DUPLICATE KEY UPDATE `updated_at` = CURRENT_TIMESTAMP;
