# MindFlow - 架构技术说明

## 系统整体架构

```mermaid
graph TB
    subgraph Frontend["前端层"]
        WebApp["React Admin Portal<br/>Ant Design + TypeScript"]
    end

    subgraph Gateway["网关层"]
        GW["Spring Cloud Gateway<br/>JWT认证 | 限流 | 路由"]
    end

    subgraph Services["微服务层"]
        KQA["Knowledge QA Service<br/>知识问答服务"]
        TS["Task Scheduler Service<br/>任务调度服务"]
        Agent["AI Agent Service<br/>智能体服务"]
    end

    subgraph AI["AI 服务层 (Python)"]
        Embed["Embedding Service<br/>Sentence Transformers"]
        LLM["LLM Service<br/>Claude / GPT-4"]
    end

    subgraph Infra["基础设施层"]
        MySQL[(MySQL)]
        Redis[(Redis)]
        Milvus[(Milvus<br/>向量数据库)]
        MinIO[(MinIO<br/>对象存储)]
        RabbitMQ[(RabbitMQ)]
        Nacos["Nacos<br/>服务注册"]
    end

    subgraph Monitor["监控层"]
        Prometheus["Prometheus"]
        Grafana["Grafana"]
        Loki["Loki"]
        Skywalking["Skywalking"]
    end

    WebApp --> GW
    GW --> KQA
    GW --> TS
    GW --> Agent
    KQA --> Embed
    KQA --> LLM
    Agent --> LLM
    KQA --> MySQL
    KQA --> Redis
    KQA --> Milvus
    KQA --> MinIO
    TS --> RabbitMQ
    Services --> Nacos
    Services --> Monitor
```

## RAG 问答流程（核心业务）

```mermaid
sequenceDiagram
    participant U as 用户
    participant GW as Gateway
    participant QA as QA Service
    participant Embed as Embedding Service
    participant Milvus as Milvus 向量库
    participant LLM as LLM Service
    participant Redis as Redis Cache

    U->>GW: 1. 提交问题
    GW->>GW: JWT 验证
    GW->>QA: 2. 转发请求
    
    QA->>Redis: 3. 查询缓存
    alt 缓存命中
        Redis-->>QA: 返回缓存结果
        QA-->>U: 直接返回答案
    else 缓存未命中
        QA->>Embed: 4. 问题向量化
        Embed-->>QA: 返回向量 [768维]
        
        QA->>Milvus: 5. 相似度搜索 (Top-K)
        Milvus-->>QA: 返回相关文档片段
        
        QA->>QA: 6. 构建 Prompt<br/>(问题 + 上下文)
        
        QA->>LLM: 7. 调用大模型生成答案
        LLM-->>QA: 流式返回答案
        
        QA->>Redis: 8. 缓存结果
        QA-->>U: 9. SSE 流式响应
    end
```

## 文档上传与向量化流程

```mermaid
flowchart TB
    subgraph Upload["文档上传"]
        A[用户上传文档] --> B{文件类型检查}
        B -->|PDF/DOC/TXT| C[保存到 MinIO]
        B -->|不支持| X[返回错误]
    end

    subgraph Process["异步处理"]
        C --> D[发送 MQ 消息]
        D --> E[Consumer 消费]
        E --> F[文本提取]
        F --> G{文档类型}
        G -->|PDF| H[PDFBox 解析]
        G -->|DOC/DOCX| I[Apache POI 解析]
        G -->|TXT/MD| J[直接读取]
    end

    subgraph Vectorize["向量化"]
        H & I & J --> K[文本分块<br/>Chunk Size: 500]
        K --> L[调用 Embedding Service]
        L --> M[批量向量化]
        M --> N[存储到 Milvus]
        N --> O[更新文档状态]
    end

    subgraph Result["结果"]
        O --> P[状态: COMPLETED]
        P --> Q[可被检索]
    end

    style Upload fill:#e1f5fe
    style Process fill:#fff3e0
    style Vectorize fill:#e8f5e9
    style Result fill:#f3e5f5
```

## 任务调度执行流程

```mermaid
flowchart LR
    subgraph Create["任务创建"]
        A[创建任务] --> B{任务类型}
        B -->|定时任务| C[注册 Quartz Job]
        B -->|即时任务| D[发送到 MQ]
        B -->|工作流| E[解析 DAG]
    end

    subgraph Execute["任务执行"]
        C --> F[Quartz 触发]
        D --> G[Consumer 消费]
        E --> H[工作流引擎]
        
        F & G & H --> I{执行类型}
        I -->|HTTP| J[RestTemplate 调用]
        I -->|Shell| K[ProcessBuilder 执行]
        I -->|MQ| L[发送消息]
        I -->|AI| M[调用 AI 服务]
    end

    subgraph Monitor["监控"]
        J & K & L & M --> N[记录执行日志]
        N --> O{执行结果}
        O -->|成功| P[状态: SUCCESS]
        O -->|失败| Q{重试次数}
        Q -->|< 3次| R[重新入队]
        Q -->|>= 3次| S[状态: FAILED<br/>发送告警]
        R --> G
    end

    style Create fill:#e3f2fd
    style Execute fill:#fff8e1
    style Monitor fill:#fce4ec
```

## 用户认证流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant GW as Gateway
    participant Auth as Auth Service
    participant Redis as Redis
    participant DB as MySQL

    rect rgb(232, 245, 233)
        Note over U,DB: 登录流程
        U->>GW: 1. POST /auth/login
        GW->>Auth: 2. 转发登录请求
        Auth->>DB: 3. 查询用户
        DB-->>Auth: 用户信息
        Auth->>Auth: 4. 验证密码 (BCrypt)
        Auth->>Auth: 5. 生成 JWT Token
        Auth->>Redis: 6. 存储 Token (可选)
        Auth-->>U: 7. 返回 Token
    end

    rect rgb(227, 242, 253)
        Note over U,DB: 请求认证
        U->>GW: 8. 请求 API (Header: Bearer Token)
        GW->>GW: 9. JwtAuthFilter 验证
        GW->>GW: 10. 解析用户信息
        GW->>GW: 11. 注入到 Header
        GW->>Auth: 12. 转发请求
        Auth-->>U: 13. 返回结果
    end

    rect rgb(255, 243, 224)
        Note over U,DB: Token 刷新
        U->>GW: 14. POST /auth/refresh
        GW->>Auth: 15. 验证旧 Token
        Auth->>Auth: 16. 生成新 Token
        Auth-->>U: 17. 返回新 Token
    end
```

## SSE 流式响应流程

```mermaid
sequenceDiagram
    participant C as Client
    participant GW as Gateway
    participant QA as QA Service
    participant LLM as LLM Service

    C->>GW: 1. POST /qa/stream (问题)
    GW->>QA: 2. 转发请求
    
    Note over QA: 设置 SSE 响应头<br/>Content-Type: text/event-stream
    
    QA->>LLM: 3. 流式调用 LLM
    
    loop 流式返回
        LLM-->>QA: 4. Token 片段
        QA-->>C: 5. SSE Event: data: {"content": "..."}
    end
    
    QA-->>C: 6. SSE Event: data: [DONE]
    
    Note over C: 客户端处理
    C->>C: 7. EventSource 监听<br/>实时渲染文本
```

## 数据模型 ER 图

```mermaid
erDiagram
    USER ||--o{ DOCUMENT : uploads
    USER ||--o{ QA_HISTORY : asks
    USER ||--o{ TASK : creates
    USER ||--o{ CONVERSATION : owns
    
    DOCUMENT ||--o{ DOCUMENT_CHUNK : contains
    CONVERSATION ||--o{ QA_HISTORY : includes
    TASK ||--o{ TASK_EXECUTION : has

    USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar email
        varchar role
        tinyint status
        datetime created_at
    }

    DOCUMENT {
        bigint id PK
        varchar title
        varchar file_name
        varchar file_type
        bigint file_size
        varchar path
        bigint uploader_id FK
        varchar vector_status
        int chunk_count
        datetime created_at
    }

    DOCUMENT_CHUNK {
        bigint id PK
        bigint document_id FK
        int chunk_index
        text content
        varchar vector_id
        json metadata
    }

    QA_HISTORY {
        bigint id PK
        bigint user_id FK
        varchar conversation_id FK
        text question
        text answer
        json source_documents
        varchar model
        int tokens_used
        int response_time_ms
        datetime created_at
    }

    CONVERSATION {
        bigint id PK
        varchar conversation_id UK
        bigint user_id FK
        varchar title
        int message_count
        varchar status
        datetime created_at
    }

    TASK {
        bigint id PK
        varchar name
        varchar type
        varchar status
        varchar schedule
        json config
        bigint creator_id FK
        datetime next_execution_time
    }

    TASK_EXECUTION {
        bigint id PK
        bigint task_id FK
        varchar status
        datetime start_time
        datetime end_time
        int duration_ms
        text result
        text error_message
    }
```

## 技术栈总览

```mermaid
mindmap
  root((MindFlow))
    Backend
      Java 17
      Spring Boot 3.1
      Spring Cloud Gateway
      MyBatis Plus
      Nacos
      Quartz
    AI Services
      Python 3.10+
      FastAPI
      Sentence Transformers
      Claude API
      OpenAI API
    Frontend
      React 18
      TypeScript
      Ant Design 5
      Zustand
      Vite
    Storage
      MySQL 8.0
      Redis 7
      Milvus 2.3
      MinIO
      Elasticsearch
    Message Queue
      RabbitMQ 3.12
    Monitoring
      Prometheus
      Grafana
      Loki
      Alertmanager
      Skywalking
    DevOps
      Docker
      Kubernetes
      GitHub Actions
      Helm
```


### 通信架构
┌─────────────────────────────────────────────────────────────────────────────────────────┐
│                              Mindflow-AI 通信架构                                         │
└─────────────────────────────────────────────────────────────────────────────────────────┘

                                    ┌─────────────────┐
                                    │   前端 React    │
                                    │  (Admin Portal) │
                                    └────────┬────────┘
                                             │
                          ┌──────────────────┼──────────────────┐
                          │                  │                  │
                     HTTP (Axios)      WebSocket          HTTP (Axios)
                     (REST API)        (实时通知)          (REST API)
                          │                  │                  │
                          ▼                  ▼                  ▼
┌─────────────────────────────────────────────────────────────────────────────────────────┐
│                                   Gateway Service                                        │
│                            (Spring Cloud Gateway - 8080)                                │
│                    ┌─────────────────────────────────────────────┐                      │
│                    │  • JWT 认证  • 路由转发  • 限流  • 负载均衡  │                      │
│                    └─────────────────────────────────────────────┘                      │
└─────────────────────────────────────────────────────────────────────────────────────────┘
                          │                  │                  │
                          ▼                  ▼                  ▼
         ┌────────────────────────────────────────────────────────────────┐
         │                    Knowledge-QA Service (8001)                  │
         │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
         │  │ REST API     │  │ WebSocket    │  │ MQ Producer          │  │
         │  │ Controllers  │  │ Handler      │  │ (RabbitTemplate)     │  │
         │  └──────────────┘  └──────────────┘  └──────────────────────┘  │
         └────────────────────────────────────────────────────────────────┘
                          │                                    │
            HTTP (RestTemplate)                          RabbitMQ
                          │                                    │
                          ▼                                    ▼
         ┌────────────────────────┐           ┌────────────────────────────────┐
         │   Python AI Services   │           │         RabbitMQ               │
         │  ┌──────────────────┐  │           │  ┌────────────────────────┐   │
         │  │ LLM Service      │  │           │  │ Exchanges:              │   │
         │  │ (FastAPI:8000)   │  │           │  │ • document.exchange     │   │
         │  ├──────────────────┤  │           │  │ • task.exchange         │   │
         │  │ Embedding Service│  │           │  │ • notification.exchange │   │
         │  │ (FastAPI:8002)   │  │           │  └────────────────────────┘   │
         │  └──────────────────┘  │           └────────────────────────────────┘
         └────────────────────────┘                          │
                                                             ▼
                                              ┌────────────────────────────────┐
                                              │   Task-Scheduler Service       │
                                              │         (8002)                 │
                                              │  ┌────────────────────────┐   │
                                              │  │ MQ Consumer            │   │
                                              │  │ (@RabbitListener)      │   │
                                              │  │ Quartz Jobs            │   │
                                              │  └────────────────────────┘   │
                                              └────────────────────────────────┘