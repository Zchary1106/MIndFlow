# MindFlow - AI 知识问答平台 + 智能任务调度 Design Document

## 1️⃣ 项目概述

**项目名称**：MindFlow - AI Knowledge & Task Platform

**项目目标**：

- 构建企业级微服务架构，支持分布式、高可用、可扩展
- 提供 知识问答服务，基于 AI 模型（LLM + 向量检索）
- 提供 智能任务调度服务，支持工作流、定时任务和异步执行
- 前后端完整可展示，支持 PC 和移动端访问

## 2️⃣ 技术栈

| 层级 | 技术 |
|------|------|
| 微服务框架 | Spring Boot 3, Spring Cloud Alibaba / Nacos |
| 网关 | Spring Cloud Gateway + JWT + CAS |
| 数据库 | MySQL 主从 + 备份, Redis 缓存 |
| 消息队列 | RabbitMQ / Kafka |
| 文件存储 | MinIO |
| 分布式调度 / 工作流 | Quartz / Activiti |
| AI 模型服务 | Python + FastAPI + LLM (OpenAI, Anthropic, local embedding 模型) |
| 向量数据库 | Milvus / Weaviate |
| 日志 & 监控 | Skywalking |
| 容器化部署 | Docker + Kubernetes + Rancher |
| 前端 | React 18 / Vite + Ant Design / TailwindCSS |

## 3️⃣ 系统架构设计

```
┌───────────────┐
│     APP/PC    │
└───────┬───────┘
        │ HTTP / REST
┌───────▼───────┐
│     Nginx      │
└───────┬───────┘
        │
┌───────▼─────────────┐
│ Spring Cloud Gateway │
│ JWT / CAS            │
└───────┬─────────────┘
        │
┌───────▼────────────────────────┐
│ 微服务模块                    │
│ ┌───────────────┐ ┌─────────┐ │
│ │ Knowledge Q&A │ │ Task    │ │
│ │ Service       │ │ Scheduler│ │
│ └───────────────┘ └─────────┘ │
└───────┬─────────────┬─────────┘
        │             │
 ┌──────▼─────┐   ┌───▼───────┐
 │ Redis Cache │   │ MQ / Queue│
 └─────────────┘   └──────────┘
        │             │
  ┌─────▼─────────────▼─────────┐
  │ Database / MinIO / VectorDB │
  └─────────────────────────────┘
```

**说明**：

- **Knowledge Q&A Service**：AI 模型 + 向量检索
- **Task Scheduler Service**：分布式任务调度 + 工作流管理
- **Redis**：缓存热点问题 / 任务状态
- **MQ**：异步任务 / AI 模型调用队列
- **数据库 + MinIO**：存储业务数据和文档

## 4️⃣ 微服务模块设计

### 4.1 Knowledge Q&A Service

**功能**：

- 文档上传（PDF / DOC / TXT） → 向量化 → 存入 Milvus
- 用户提问 → 向量检索 + LLM 生成答案

**接口**：

- `POST /documents/upload` 上传文档
- `GET /qa/ask?question=xxx` 问答接口
- `GET /qa/history` 用户问答记录

### 4.2 Task Scheduler Service

**功能**：

- 定时任务 / 周期任务 / 异步任务
- 工作流任务（Activiti）
- AI 自动化任务（如报告生成、数据分析）

**接口**：

- `POST /tasks/create` 创建任务
- `GET /tasks/list` 任务列表
- `POST /tasks/execute` 执行任务
- `GET /tasks/logs` 任务执行日志

## 5️⃣ 数据库设计（MySQL）

### 5.1 用户表 user

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| username | varchar | 用户名 |
| password | varchar | 加密密码 |
| role | varchar | 用户角色 |

### 5.2 文档表 document

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| title | varchar | 文档标题 |
| path | varchar | 存储路径（MinIO） |
| uploader_id | bigint | 上传用户 |

### 5.3 问答记录表 qa_history

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| user_id | bigint | 用户 |
| question | text | 用户问题 |
| answer | text | AI 回答 |
| created_at | datetime | 提问时间 |

### 5.4 任务表 task

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| name | varchar | 任务名称 |
| type | varchar | 定时/工作流/AI |
| status | varchar | 状态（pending/running/done） |
| creator_id | bigint | 创建用户 |
| schedule | varchar | cron 表达式 |
| created_at | datetime | 创建时间 |

## 6️⃣ AI 模型服务设计

**Embedding 服务**：

- 文档向量化 → 存 Milvus

**LLM 问答服务**：

- 检索向量 → 拼接上下文 → 调用 LLM 模型生成答案

**接口示例**：

- `POST /ai/embed` → 返回向量
- `POST /ai/generate` → 返回回答文本

## 7️⃣ 前端设计

**技术栈**：React 18 + TailwindCSS / Ant Design

**主要页面**：

- 登录 / 注册
- 文档管理 / 上传
- 问答页面
- 任务管理 / 创建 / 执行 / 日志
- 管理后台（用户 / 角色 / 权限）

## 8️⃣ 部署方案

**容器化**：Docker + Kubernetes

**微服务管理**：Rancher

**CI/CD**：Jenkins → Docker Build → Push → K8s Deploy

**监控 & 日志**：

- Skywalking 收集链路追踪
- ELK / Prometheus + Grafana

## 9️⃣ 安全 & 权限

- **网关统一认证**：JWT + CAS
- **微服务鉴权**：Shiro / Spring Security
- **敏感数据加密**：数据库字段加密 + HTTPS

## 10️⃣ 扩展性 & 技术亮点

- **可扩展 AI 模型**：可替换或增加新模型
- **向量数据库**：支持大规模文档问答
- **分布式任务调度**：任务可跨服务执行
- **微服务化**：模块化，易于横向扩展
- **企业级标准**：监控、日志、配置中心、CI/CD 全覆盖

## 11️⃣ 已实现的高级功能模块

### 11.1 Milvus 向量搜索 🔍

**架构设计**：
```
文档上传 → 文本分块 → Embedding 服务 → 向量存储 (Milvus)
      ↓
用户提问 → Query 向量化 → 相似度检索 → Top-K 结果 → LLM 生成答案
```

**核心组件**：
- `VectorStoreService` - 向量存储抽象接口
- `MilvusVectorStoreService` - Milvus 实现 (IVF_FLAT 索引, L2 距离)
- `InMemoryVectorStoreService` - 内存回退实现 (余弦相似度)
- `DocumentProcessService` - 文档分块和向量化服务

**配置参数**：
| 参数 | 默认值 | 说明 |
|------|--------|------|
| rag.chunk-size | 500 | 文档分块大小 |
| rag.chunk-overlap | 50 | 分块重叠字符数 |
| rag.top-k | 5 | 检索结果数量 |
| rag.similarity-threshold | 0.7 | 相似度阈值 |

### 11.2 SSE 流式响应 📡

**技术实现**：
- Spring `SseEmitter` + 异步线程池
- 支持 RAG 检索状态回调
- LLM 服务流式调用转发
- Mock 回退机制

**API 接口**：
- `POST /api/qa/stream/ask` - 流式问答
- `GET /api/qa/stream/test` - SSE 连接测试

**事件类型**：
| 事件 | 说明 |
|------|------|
| start | 开始处理 |
| context | 检索完成 |
| token | 流式 token |
| done | 完成 |
| error | 错误 |

### 11.3 用户管理持久化 👤

**数据库表**：`user`
```sql
CREATE TABLE user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    role ENUM('USER', 'ADMIN', 'MANAGER'),
    status TINYINT DEFAULT 1,
    avatar VARCHAR(500),
    last_login_time DATETIME,
    last_login_ip VARCHAR(45)
);
```

**权限模型**：
- ADMIN: 全部权限 (`*:*:*`)
- MANAGER: 文档和问答管理 (`document:*`, `qa:*`)
- USER: 基本使用 (`document:view`, `qa:ask`)

### 11.4 邮件告警服务 📧

**告警类型**：
| 类型 | 触发场景 |
|------|----------|
| 系统错误 | 未捕获异常、服务崩溃 |
| 任务失败 | 定时任务执行失败 |
| 健康检查 | 服务不可用 |
| 安全告警 | 多次登录失败、异常 IP |
| 资源告警 | CPU/内存/磁盘超阈值 |
| AI 服务 | LLM/Embedding 调用失败 |

**防抖机制**：
- Redis 频率限制 (默认 5 分钟)
- 相同类型告警不重复发送

### 11.5 会话上下文管理 💬

**存储结构** (Redis)：
```
conversation:{id} → List<Message>     # 消息列表
conversation:meta:{id} → Hash         # 会话元信息
user:conversations:{userId} → Set     # 用户会话集合
```

**API 接口**：
- `POST /api/conversations` - 创建会话
- `GET /api/conversations` - 获取用户会话列表
- `GET /api/conversations/{id}/messages` - 获取历史消息
- `DELETE /api/conversations/{id}` - 删除会话

**上下文构建**：
- Token 估算 (每 4 字符 ≈ 1 token)
- 自动截断超长历史
- 保留最近 N 条消息

### 11.6 API 调用统计 📊

**统计维度**：
- 每日调用量 (总数/成功/失败)
- 响应时间 (平均/最大/最小)
- 热门接口 Top N
- 用户调用统计
- 错误码分布
- 实时 QPS

**存储结构** (Redis)：
```
api:stats:daily:{date} → Hash       # 每日统计
api:stats:endpoint:{date}:{key} → Hash  # 接口统计
api:stats:user:{userId} → Hash      # 用户统计
api:stats:error:{date} → Hash       # 错误统计
```

**API 接口**：
- `GET /api/stats/today` - 今日统计
- `GET /api/stats/range` - 日期范围统计
- `GET /api/stats/top-endpoints` - 热门接口
- `GET /api/stats/qps` - 实时 QPS
- `GET /api/stats/dashboard` - 仪表盘聚合数据

## 12️⃣ 国际化支持 (i18n) 🌍

**前端实现**：
- `i18next` + `react-i18next`
- Zustand 状态持久化
- 支持语言：简体中文 (zh-CN)、英文 (en-US)

**翻译覆盖**：
- 菜单导航
- 表单标签
- 错误提示
- 时间格式化

## 13️⃣ 前端高级功能

### 13.1 全局搜索 (Ctrl+K) 🔎
- 毛玻璃效果 UI
- 快捷键触发
- 实时搜索建议
- 支持页面跳转和操作执行

### 13.2 深色模式 🌙
- 主题状态持久化
- 全局样式切换
- Ant Design 主题适配

### 13.3 AI 助手入口 🤖
- 浮动入口按钮
- 快速问答对话框
- 流式响应展示

### 13.4 Markdown 渲染
- `react-markdown` + `rehype-highlight`
- 代码高亮
- 表格和列表支持

## 14️⃣ 文档文本提取服务 📄

**支持格式**：
| 格式 | 处理库 | 说明 |
|------|--------|------|
| PDF | Apache PDFBox 3.0.1 | 全文本提取 |
| DOC/DOCX | Apache POI 5.2.5 (XWPFDocument) | Word 文档 |
| XLS/XLSX | Apache POI 5.2.5 (XSSFWorkbook) | Excel 表格 |
| TXT/MD | Java IO | 纯文本 |

**处理流程**：
```
文档上传 → MinIO 存储 → MQ 消息 → 文本提取 → 向量化 → Milvus 存储
```

**核心组件**：
- `DocumentExtractService` - 提取接口
- `DocumentExtractServiceImpl` - 多格式实现
- `DocumentMessageConsumer` - MQ 消费者集成

## 15️⃣ 任务调度执行引擎 ⚙️

**支持任务类型**：
| 类型 | 实现 | 说明 |
|------|------|------|
| HTTP | RestTemplate | GET/POST 请求调用外部 API |
| Shell | ProcessBuilder | 系统命令执行（带超时控制） |
| MQ | RabbitTemplate | 发送消息到指定队列 |
| AI | HTTP Client | 调用 AI 服务（摘要/问答） |
| Workflow | 状态机 | 多步骤工作流处理 |

**执行流程**：
```
Quartz 触发 → MQ 消息 → TaskExecutionConsumer → 执行任务 → 更新状态 → 记录日志
```

**错误处理**：
- 超时控制 (默认 30 秒)
- 重试机制 (3 次)
- 死信队列 (DLQ)
- 执行状态持久化

## 16️⃣ 用户注册与认证持久化 🔐

**注册流程**：
```
用户提交 → 检查用户名/邮箱唯一性 → BCrypt 加密密码 → 数据库持久化 → 返回成功
```

**数据验证**：
- 用户名唯一性检查
- 邮箱唯一性检查
- 密码强度验证
- 邮箱格式验证

**密码安全**：
- BCrypt 哈希加密
- 盐值自动生成
- 密码修改持久化