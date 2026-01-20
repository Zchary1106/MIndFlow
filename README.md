# MindFlow - AI Knowledge Platform

A comprehensive AI-powered knowledge Q&A platform with intelligent task scheduling, RAG (Retrieval-Augmented Generation), and Agent framework.

## 📋 Overview

This platform provides:
- **AI Knowledge Q&A Service**: Upload documents, create vector embeddings, and ask questions with LLM-powered answers
- **Task Scheduler Service**: Distributed task scheduling with support for cron jobs, workflows, and AI automation
- **Enterprise Architecture**: Microservices with Spring Boot 3, Spring Cloud, and FastAPI
- **Production Ready**: Docker, Kubernetes, monitoring, and CI/CD support

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Nginx/LB                                │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│              Spring Cloud Gateway (Port: 8000)               │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          │
│  │  Sentinel   │  │    JWT      │  │   Routing   │          │
│  │  Rate Limit │  │   Auth      │  │             │          │
│  └─────────────┘  └─────────────┘  └─────────────┘          │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│                  Microservices Layer                         │
│  ┌─────────────────────────┐  ┌─────────────────────────┐   │
│  │  Knowledge QA Service   │  │  Task Scheduler Service │   │
│  │      (Port: 8081)       │  │      (Port: 8082)       │   │
│  │  ┌───────┐ ┌──────────┐ │  │  ┌───────┐ ┌─────────┐  │   │
│  │  │Circuit│ │Distributed│ │  │  │OpenFei│ │ Quartz  │  │   │
│  │  │Breaker│ │   Lock   │ │  │  │   gn  │ │         │  │   │
│  │  └───────┘ └──────────┘ │  │  └───────┘ └─────────┘  │   │
│  └─────────────────────────┘  └─────────────────────────┘   │
└───────┬──────────────────┬─────────────────┬────────────────┘
        │                  │                 │
┌───────▼────────┐  ┌──────▼───────┐  ┌──────▼───────┐
│ AI Services    │  │ Data Layer   │  │ Observability│
│ ┌────────────┐ │  │ - MySQL      │  │ - Nacos      │
│ │ Embedding  │ │  │ - Redis      │  │ - Skywalking │
│ │   (8001)   │ │  │ - RabbitMQ   │  │ - ELK Stack  │
│ │            │ │  │ - MinIO      │  │ - Kibana     │
│ │ LLM (8002) │ │  │ - Milvus     │  │              │
│ └────────────┘ │  └──────────────┘  └──────────────┘
└────────────────┘
```

## 🚀 Tech Stack

### Backend Services
- **Java 17** with Spring Boot 3.1.5
- **Spring Cloud Gateway** - API Gateway with JWT authentication
- **Spring Cloud Alibaba** - Service discovery with Nacos
- **MyBatis Plus** - Database ORM
- **Druid** - Database connection pool
- **Resilience4j** - Circuit breaker and fault tolerance
- **Sentinel** - Rate limiting and flow control
- **OpenFeign** - Declarative REST client
- **Redisson** - Distributed locks and caching

### AI Services (Python)
- **FastAPI** - High-performance async API framework
- **Sentence Transformers** - Document embedding
- **Anthropic Claude** & **OpenAI GPT** - LLM integration

### Infrastructure
- **MySQL 8.0** - Primary database (master-slave support)
- **Redis 7** - Caching and session storage
- **RabbitMQ 3.12** - Message queue
- **MinIO** - Object storage for documents
- **Milvus 2.3** - Vector database for embeddings
- **Nacos 2.2** - Service discovery and configuration center
- **Skywalking 9.5** - APM and distributed tracing
- **ELK Stack** - Centralized logging (Elasticsearch, Logstash, Kibana)

### Frontend
- **React 18** with TypeScript
- **Vite** - Build tool
- **Ant Design** - UI component library
- **TailwindCSS** - Utility-first CSS

### DevOps
- **Docker** & **Docker Compose** - Containerization
- **Kubernetes** - Orchestration
- **Nginx** - Reverse proxy and load balancer

## 📦 Project Structure

```
mindflow/
├── backend/
│   ├── common/
│   │   ├── common-core/          # Shared utilities
│   │   ├── common-security/      # JWT and authentication
│   │   ├── common-database/      # Database configuration
│   │   └── common-redis/         # Redis configuration
│   ├── gateway-service/          # API Gateway
│   ├── knowledge-qa-service/     # Q&A microservice
│   ├── task-scheduler-service/   # Task scheduling
│   └── pom.xml
├── ai-services/
│   ├── embedding-service/        # Text embedding (Python)
│   └── llm-service/              # LLM integration (Python)
├── frontend/
│   └── admin-portal/             # React admin UI
├── infrastructure/
│   ├── docker/
│   │   └── docker-compose.yml    # Local development stack
│   ├── kubernetes/               # K8s manifests
│   └── scripts/
│       └── init-db.sql           # Database schema
└── docs/
```

## 🛠️ Getting Started

### Prerequisites

- **Java 17+**
- **Maven 3.8+**
- **Python 3.10+**
- **Node.js 18+**
- **Docker** & **Docker Compose**
- **Kubernetes** (optional, for production)

### Quick Start with Docker Compose

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd mindflow
   ```

2. **Set up environment variables**
   ```bash
   # Create .env file in infrastructure/docker/
   cat > infrastructure/docker/.env << EOF
   ANTHROPIC_API_KEY=your_anthropic_api_key
   OPENAI_API_KEY=your_openai_api_key
   EOF
   ```

3. **Start infrastructure services**
   ```bash
   cd infrastructure/docker
   docker-compose up -d mysql redis rabbitmq minio nacos milvus etcd skywalking-oap skywalking-ui
   ```

4. **Wait for services to be healthy** (check with `docker-compose ps`)

5. **Initialize database**
   ```bash
   # Database will be initialized automatically from init-db.sql
   # Default admin user: admin / admin123
   ```

6. **Start AI services**
   ```bash
   # Terminal 1: Embedding Service
   cd ai-services/embedding-service
   pip install -r requirements.txt
   python main.py

   # Terminal 2: LLM Service
   cd ai-services/llm-service
   pip install -r requirements.txt
   python main.py
   ```

7. **Build and run backend services**
   ```bash
   cd backend

   # Build all modules
   mvn clean install -DskipTests

   # Run Gateway Service
   cd gateway-service
   mvn spring-boot:run

   # Run Knowledge QA Service (new terminal)
   cd knowledge-qa-service
   mvn spring-boot:run

   # Run Task Scheduler Service (new terminal)
   cd task-scheduler-service
   mvn spring-boot:run
   ```

8. **Start frontend**
   ```bash
   cd frontend/admin-portal
   npm install
   npm run dev
   ```

9. **Access the services**
   - Frontend: http://localhost:5173
   - API Gateway: http://localhost:8000
   - Nacos Console: http://localhost:8848/nacos (nacos/nacos)
   - MinIO Console: http://localhost:9001 (minioadmin/minioadmin123)
   - RabbitMQ Management: http://localhost:15672 (admin/admin123)
   - Skywalking UI: http://localhost:8080

### Development with Docker

To run everything in Docker:

```bash
cd infrastructure/docker
docker-compose up -d
```

This will start all services including the backend microservices.

## 🔑 API Documentation

### Authentication

All API requests (except `/auth/*`) require JWT authentication:

```bash
# Login
curl -X POST http://localhost:8000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'

# Use the returned token in subsequent requests
curl -X GET http://localhost:8000/api/qa/history \
  -H "Authorization: Bearer <your-token>"
```

### Knowledge Q&A APIs

#### Upload Document
```bash
POST /api/documents/upload
Content-Type: multipart/form-data

Parameters:
- file: File (PDF, DOC, DOCX, TXT)
- title: string
```

#### Ask Question
```bash
POST /api/qa/ask
Content-Type: application/json

{
  "question": "What is the project about?",
  "model": "claude"  # or "gpt"
}
```

#### Get Q&A History
```bash
GET /api/qa/history?page=1&size=20
```

### Task Scheduler APIs

#### Create Task
```bash
POST /api/tasks/create
Content-Type: application/json

{
  "name": "Daily Report",
  "description": "Generate daily report",
  "type": "SCHEDULED",
  "schedule": "0 0 9 * * ?",  # Cron expression
  "config": {
    "reportType": "daily",
    "recipients": ["admin@example.com"]
  }
}
```

#### Execute Task
```bash
POST /api/tasks/{id}/execute
```

#### Get Task Logs
```bash
GET /api/tasks/{id}/logs?page=1&size=20
```

### AI Service APIs

#### Create Embedding
```bash
POST http://localhost:8001/api/embed
Content-Type: application/json

{
  "text": "Your text to embed",
  "normalize": true
}
```

#### Generate Answer
```bash
POST http://localhost:8002/api/generate
Content-Type: application/json

{
  "question": "What is machine learning?",
  "context": "Machine learning is a subset of AI...",
  "model": "claude",
  "max_tokens": 1000
}
```

## 📊 Database Schema

### Core Tables

- **user** - User accounts and authentication
- **document** - Uploaded documents metadata
- **qa_history** - Q&A interaction history
- **task** - Task definitions
- **task_execution** - Task execution logs
- **system_config** - System configuration
- **audit_log** - Audit trail

See [infrastructure/scripts/init-db.sql](infrastructure/scripts/init-db.sql) for complete schema.

## 🛡️ Microservices Advanced Features

### 1. Circuit Breaker (Resilience4j)

AI service calls are protected with circuit breaker pattern to prevent cascade failures:

```java
// Automatic fallback when AI service is unavailable
@CircuitBreaker(name = "aiService", fallbackMethod = "fallbackAnswer")
public String getAnswer(String question) {
    return aiServiceClient.generateAnswer(question);
}
```

**Configuration** in `application.yml`:
```yaml
resilience4j:
  circuitbreaker:
    instances:
      aiService:
        failureRateThreshold: 60
        slowCallDurationThreshold: 30s
        waitDurationInOpenState: 60s
```

**Monitor circuit breaker status**:
```bash
GET /api/monitor/circuit-breakers
GET /api/monitor/circuit-breakers/ai
POST /api/monitor/circuit-breakers/{name}/reset
```

### 2. Rate Limiting (Sentinel)

Gateway-level rate limiting to protect backend services:

| API Group | Rate Limit | Description |
|-----------|------------|-------------|
| `/api/auth/**` | 10 QPS | Prevent brute force attacks |
| `/api/qa/**` | 20 QPS | Protect AI service |
| `/api/agent/**` | 30 QPS | Agent execution limit |
| `/api/documents/**` | 50 QPS | Document operations |
| `/api/tasks/**` | 30 QPS | Task operations |

**Monitor and update rules**:
```bash
GET /api/sentinel/rules
GET /api/sentinel/metrics
POST /api/sentinel/rules/update
```

### 3. Service-to-Service Communication (OpenFeign)

Declarative REST client for inter-service communication:

```java
@FeignClient(name = "knowledge-qa-service", 
             fallbackFactory = KnowledgeServiceClientFallbackFactory.class)
public interface KnowledgeServiceClient {
    
    @PostMapping("/api/qa/ask")
    QAResponseDTO ask(@RequestBody QARequestDTO request);
    
    @GetMapping("/api/documents")
    List<DocumentDTO> getDocuments();
}
```

Features:
- Automatic service discovery via Nacos
- Built-in load balancing
- Fallback on service failure
- Configurable timeout and retry

### 4. Distributed Lock (Redisson)

Prevent concurrent access issues in distributed environment:

```java
// Method 1: Annotation-based
@DistributedLock(key = "'document:' + #documentId", waitTime = 10, leaseTime = 30)
public void processDocument(Long documentId) {
    // Business logic
}

// Method 2: Programmatic
distributedLockUtil.executeWithLock("document:" + docId, () -> {
    // Business logic
    return result;
});
```

Lock types supported:
- Reentrant Lock (default)
- Read/Write Lock
- Fair Lock

### 5. Dynamic Configuration (Nacos)

Centralized configuration management with hot reload:

```yaml
# bootstrap.yml
spring:
  cloud:
    nacos:
      config:
        server-addr: localhost:8848
        file-extension: yaml
        refresh-enabled: true
        shared-configs:
          - data-id: common-database.yaml
          - data-id: common-redis.yaml
```

**Configuration refresh** - Use `@RefreshScope` annotation:
```java
@RefreshScope
@ConfigurationProperties(prefix = "ai-service")
public class AIServiceProperties {
    private String llmUrl;
    private boolean mockEnabled;
    // Auto-refresh when config changes in Nacos
}
```

### 6. Centralized Logging (ELK)

Structured JSON logging with MDC context:

```
{
  "@timestamp": "2025-12-10T10:30:00.000+08:00",
  "service": "knowledge-qa-service",
  "traceId": "abc123def456",
  "userId": "1",
  "level": "INFO",
  "message": "Request completed: GET /api/qa/ask - 150ms",
  "requestUri": "/api/qa/ask",
  "clientIp": "192.168.1.100"
}
```

**Log correlation**: All logs include `traceId` for distributed tracing across services.

## 🔧 Configuration

### Application Configuration

Each service has its own `application.yml` file with profiles:
- **default** - Local development
- **docker** - Docker Compose environment
- **prod** - Production environment

### Environment Variables

Key environment variables:

```bash
# Database
MYSQL_HOST=localhost
MYSQL_DATABASE=mindflow
MYSQL_USER=root
MYSQL_PASSWORD=root123

# Redis
REDIS_HOST=localhost
REDIS_PASSWORD=redis123

# Service Discovery
NACOS_SERVER_ADDR=localhost:8848

# AI Services
ANTHROPIC_API_KEY=your_key
OPENAI_API_KEY=your_key

# MinIO
MINIO_ENDPOINT=http://localhost:9000
MINIO_ACCESS_KEY=minioadmin
MINIO_SECRET_KEY=minioadmin123

# Milvus
MILVUS_HOST=localhost
MILVUS_PORT=19530
```

## 🚢 Deployment

### Kubernetes Deployment

1. **Build Docker images**
   ```bash
   # Backend services
   cd backend/gateway-service
   docker build -t enterprise-ai/gateway-service:latest .

   # Repeat for other services...
   ```

2. **Apply Kubernetes manifests**
   ```bash
   kubectl apply -f infrastructure/kubernetes/namespaces/
   kubectl apply -f infrastructure/kubernetes/deployments/
   kubectl apply -f infrastructure/kubernetes/services/
   kubectl apply -f infrastructure/kubernetes/ingress/
   ```

3. **Verify deployment**
   ```bash
   kubectl get pods -n enterprise-ai
   kubectl get services -n enterprise-ai
   ```

## 📈 Monitoring

### ELK Stack (Centralized Logging)

Start ELK services:
```bash
cd infrastructure/docker
docker-compose up -d elasticsearch logstash kibana
```

Access points:
- **Kibana**: http://localhost:5601 - Log visualization and analysis
- **Elasticsearch**: http://localhost:9200 - Search and analytics engine

Log format includes:
- `traceId` - Distributed trace correlation
- `userId` - User identification
- `requestUri` - Request path
- `clientIp` - Client IP address

### Skywalking APM

Access Skywalking UI at http://localhost:8080 to view:
- Service topology
- Service metrics
- Trace analysis
- Performance profiling

### Health Checks

All services expose health check endpoints:

```bash
# Gateway
curl http://localhost:8000/actuator/health

# Knowledge QA Service
curl http://localhost:8081/actuator/health

# Embedding Service
curl http://localhost:8001/health

# LLM Service
curl http://localhost:8002/health
```

### Monitoring Endpoints

```bash
# Circuit Breaker Status
curl http://localhost:8081/api/monitor/circuit-breakers
curl http://localhost:8081/api/monitor/health

# Sentinel Rate Limit Rules
curl http://localhost:8000/api/sentinel/rules
curl http://localhost:8000/api/sentinel/metrics

# Actuator Endpoints
curl http://localhost:8081/actuator/circuitbreakers
curl http://localhost:8081/actuator/metrics
```

## 🧪 Testing

```bash
# Backend unit tests
cd backend
mvn test

# Backend integration tests
mvn verify

# AI services tests
cd ai-services/embedding-service
pytest tests/

# Frontend tests
cd frontend/admin-portal
npm run test
```

## 📝 Development Guidelines

### Code Style

- **Java**: Follow Google Java Style Guide
- **Python**: Follow PEP 8
- **TypeScript/React**: Follow Airbnb React Style Guide

### Commit Messages

Follow Conventional Commits:
```
feat: Add document upload feature
fix: Fix authentication token expiration
docs: Update API documentation
refactor: Refactor Q&A service
test: Add unit tests for embedding service
```

### Branch Strategy

- `main` - Production-ready code
- `develop` - Development branch
- `feature/*` - Feature branches
- `hotfix/*` - Hotfix branches

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'feat: Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is proprietary software. All rights reserved.

## 🆘 Support

For issues and questions:
- Create an issue in the repository
- Contact the development team
- Check the [documentation](docs/)

## 🎯 Roadmap

- [x] Phase 1: Core Platform (Completed)
  - [x] Infrastructure setup
  - [x] Backend microservices
  - [x] AI services integration
  - [x] Basic frontend

- [x] Phase 2: Microservices Enhancement (Completed)
  - [x] Circuit Breaker (Resilience4j)
  - [x] Rate Limiting (Sentinel)
  - [x] Service-to-Service Communication (OpenFeign)
  - [x] Distributed Lock (Redisson)
  - [x] Dynamic Configuration (Nacos Config)
  - [x] Centralized Logging (ELK Stack)

- [ ] Phase 3: Enhanced Features (In Progress)
  - [ ] Advanced workflow engine (Activiti integration)
  - [ ] Real-time notifications (WebSocket)
  - [ ] Enhanced document processing (OCR, table extraction)
  - [ ] Multi-language support

- [ ] Phase 4: Enterprise Features
  - [ ] SSO integration (CAS, LDAP)
  - [ ] Advanced RBAC
  - [ ] Audit and compliance features
  - [ ] Data encryption at rest

- [ ] Phase 5: AI Enhancements
  - [ ] Fine-tuned models for specific domains
  - [ ] Multimodal support (images, audio)
  - [ ] Advanced RAG techniques
  - [ ] Model performance monitoring
