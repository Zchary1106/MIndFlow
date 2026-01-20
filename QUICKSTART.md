# 🚀 快速启动指南 (Quick Start Guide)

MindFlow AI Platform 完整启动手册

---

## 📋 目录

1. [环境要求](#1-环境要求)
2. [基础设施启动](#2-基础设施启动)
3. [Python AI 服务启动](#3-python-ai-服务启动)
4. [Java 后端服务启动](#4-java-后端服务启动)
5. [前端启动](#5-前端启动)
6. [监控日志系统启动](#6-监控日志系统启动)
7. [服务验证](#7-服务验证)
8. [常见问题排查](#8-常见问题排查)
9. [服务端口一览](#9-服务端口一览)
10. [完全重置](#10-完全重置)

---

## 1. 环境要求

### 1.1 必需软件

| 软件 | 版本要求 | 检查命令 |
|------|---------|---------|
| Java | 17+ | `java -version` |
| Maven | 3.8+ | `mvn -version` |
| Python | 3.10+ | `python --version` |
| Node.js | 18+ | `node --version` |
| Docker | 20+ | `docker --version` |
| Docker Compose | 2.0+ | `docker-compose --version` |

### 1.2 系统资源要求

```
CPU:      4 核心以上 (推荐 8 核心)
内存:     16GB 以上 (推荐 32GB)
磁盘:     50GB 可用空间
Docker:   分配至少 8GB 内存
```

### 1.3 Windows 环境检查 (PowerShell)

```powershell
# 一键检查所有环境
Write-Host "===== 环境检查 =====" -ForegroundColor Green
Write-Host "Java: " -NoNewline; java -version 2>&1 | Select-Object -First 1
Write-Host "Maven: " -NoNewline; mvn -version 2>&1 | Select-Object -First 1
Write-Host "Python: " -NoNewline; python --version
Write-Host "Node.js: " -NoNewline; node --version
Write-Host "Docker: " -NoNewline; docker --version
Write-Host "Docker Compose: " -NoNewline; docker-compose --version
```

---

## 2. 基础设施启动

基础设施包括：MySQL、Redis、Nacos、RabbitMQ、MinIO、Milvus、Elasticsearch 等。

### 2.1 创建环境配置文件

```powershell
# 进入 Docker 配置目录
cd infrastructure/docker

# 创建 .env 文件 (配置 AI API Key)
@"
# AI Service API Keys
ANTHROPIC_API_KEY=sk-ant-your-key-here
OPENAI_API_KEY=sk-your-key-here

# Database
MYSQL_ROOT_PASSWORD=root123
MYSQL_DATABASE=mindflow

# Redis  
REDIS_PASSWORD=redis123

# RabbitMQ
RABBITMQ_USER=admin
RABBITMQ_PASSWORD=admin123

# Grafana (监控)
GRAFANA_PASSWORD=admin123
"@ | Out-File -FilePath .env -Encoding UTF8
```

### 2.2 分步启动基础设施 (推荐首次使用)

**按照依赖顺序启动，确保服务健康：**

```powershell
# ===== Step 1: 启动数据库 (MySQL) =====
cd infrastructure/docker

docker-compose up -d mysql
Write-Host "等待 MySQL 启动..." -ForegroundColor Yellow
Start-Sleep -Seconds 30

# 验证 MySQL
docker-compose exec mysql mysqladmin ping -h localhost -uroot -proot123
# 应该显示: mysqld is alive

# ===== Step 2: 启动缓存 (Redis) =====
docker-compose up -d redis
Start-Sleep -Seconds 10

# 验证 Redis
docker-compose exec redis redis-cli -a redis123 ping
# 应该显示: PONG

# ===== Step 3: 启动消息队列 (RabbitMQ) =====
docker-compose up -d rabbitmq
Start-Sleep -Seconds 20

# ===== Step 4: 启动对象存储 (MinIO) =====
docker-compose up -d minio
Start-Sleep -Seconds 10

# ===== Step 5: 启动向量数据库依赖 (etcd) =====
docker-compose up -d etcd
Start-Sleep -Seconds 10

# ===== Step 6: 启动向量数据库 (Milvus) =====
docker-compose up -d milvus
Start-Sleep -Seconds 30

# ===== Step 7: 启动服务注册中心 (Nacos) =====
docker-compose up -d nacos
Write-Host "等待 Nacos 启动..." -ForegroundColor Yellow
Start-Sleep -Seconds 40

# 验证 Nacos
curl http://localhost:8848/nacos/

# ===== Step 8: 启动链路追踪 (Skywalking) =====
docker-compose up -d skywalking-oap
Start-Sleep -Seconds 30
docker-compose up -d skywalking-ui

# ===== Step 9: 启动日志系统 (ELK) =====
docker-compose up -d elasticsearch
Start-Sleep -Seconds 40
docker-compose up -d logstash kibana
```

### 2.3 一键启动所有基础设施 (快速模式)

```powershell
cd infrastructure/docker
docker-compose up -d

# 等待服务就绪 (大约 2-3 分钟)
Write-Host "等待所有服务启动..." -ForegroundColor Yellow
Start-Sleep -Seconds 180

# 检查所有服务状态
docker-compose ps
```

### 2.4 验证基础设施状态

```powershell
# 查看所有容器状态
docker-compose ps

# 应该看到以下服务都是 Up 状态:
# enterprise-mysql         - running (healthy)
# enterprise-redis         - running (healthy)
# enterprise-nacos         - running (healthy)
# enterprise-rabbitmq      - running (healthy)
# enterprise-minio         - running (healthy)
# enterprise-milvus        - running (healthy)
# enterprise-etcd          - running
# enterprise-elasticsearch - running (healthy)
# enterprise-skywalking-oap- running
# enterprise-skywalking-ui - running
```

---

## 3. Python AI 服务启动

AI 服务包括：Embedding Service (向量化) 和 LLM Service (大语言模型)

### 3.1 创建 Python 虚拟环境 (推荐)

```powershell
# 创建虚拟环境
cd ai-services
python -m venv venv

# 激活虚拟环境 (Windows PowerShell)
.\venv\Scripts\Activate.ps1

# 如果遇到执行策略问题，运行:
# Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
```

### 3.2 启动 Embedding Service (Terminal 1)

```powershell
# 新建终端窗口 1
cd ai-services/embedding-service

# 安装依赖
pip install -r requirements.txt

# 设置环境变量 (可选)
$env:MODEL_NAME = "all-MiniLM-L6-v2"
$env:MAX_WORKERS = "4"

# 启动服务
python main.py

# 预期输出:
# INFO:     Started server process [xxxxx]
# INFO:     Uvicorn running on http://0.0.0.0:8001
```

### 3.3 启动 LLM Service (Terminal 2)

```powershell
# 新建终端窗口 2
cd ai-services/llm-service

# 安装依赖
pip install -r requirements.txt

# 设置 API Key (重要!)
$env:ANTHROPIC_API_KEY = "sk-ant-your-key-here"
$env:OPENAI_API_KEY = "sk-your-key-here"

# 启动服务
python main.py

# 预期输出:
# INFO:     Started server process [xxxxx]
# INFO:     Uvicorn running on http://0.0.0.0:8002
```

### 3.4 验证 AI 服务

```powershell
# 测试 Embedding Service
curl http://localhost:8001/health

# 测试 LLM Service
curl http://localhost:8002/health

# 测试向量化功能
curl -X POST http://localhost:8001/embed `
  -H "Content-Type: application/json" `
  -d '{"texts": ["Hello World"]}'
```

---

## 4. Java 后端服务启动

后端服务包括：Gateway Service、Knowledge QA Service、Task Scheduler Service

### 4.1 编译所有后端模块 (Terminal 3)

```powershell
# 进入后端根目录
cd backend

# 清理并编译 (跳过测试加快速度)
mvn clean install -DskipTests

# 预期输出:
# [INFO] BUILD SUCCESS
# [INFO] Total time: xx:xx min
```

### 4.2 启动 Gateway Service (Terminal 3)

```powershell
# 网关服务 - 负责路由和认证
cd backend/gateway-service

# 设置环境变量
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:NACOS_SERVER_ADDR = "localhost:8848"
$env:REDIS_HOST = "localhost"
$env:REDIS_PASSWORD = "redis123"

# 启动服务
mvn spring-boot:run

# 预期输出:
# Started GatewayApplication in x.xxx seconds
# Gateway Service started on port 8000
```

### 4.3 启动 Knowledge QA Service (Terminal 4)

```powershell
# 新建终端窗口 4
cd backend/knowledge-qa-service

# 设置环境变量
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:NACOS_SERVER_ADDR = "localhost:8848"
$env:MYSQL_HOST = "localhost"
$env:MYSQL_DATABASE = "mindflow"
$env:MYSQL_USER = "root"
$env:MYSQL_PASSWORD = "root123"
$env:REDIS_HOST = "localhost"
$env:REDIS_PASSWORD = "redis123"
$env:MINIO_ENDPOINT = "http://localhost:9000"
$env:MINIO_ACCESS_KEY = "minioadmin"
$env:MINIO_SECRET_KEY = "minioadmin123"
$env:MILVUS_HOST = "localhost"
$env:MILVUS_PORT = "19530"
$env:EMBEDDING_SERVICE_URL = "http://localhost:8001"
$env:LLM_SERVICE_URL = "http://localhost:8002"

# 启动服务
mvn spring-boot:run

# 预期输出:
# Started KnowledgeQAApplication in x.xxx seconds
# Knowledge QA Service started on port 8081
```

### 4.4 启动 Task Scheduler Service (Terminal 5)

```powershell
# 新建终端窗口 5
cd backend/task-scheduler-service

# 设置环境变量
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:NACOS_SERVER_ADDR = "localhost:8848"
$env:MYSQL_HOST = "localhost"
$env:MYSQL_DATABASE = "mindflow"
$env:MYSQL_USER = "root"
$env:MYSQL_PASSWORD = "root123"
$env:REDIS_HOST = "localhost"
$env:REDIS_PASSWORD = "redis123"
$env:RABBITMQ_HOST = "localhost"
$env:RABBITMQ_USER = "admin"
$env:RABBITMQ_PASSWORD = "admin123"

# 启动服务
mvn spring-boot:run

# 预期输出:
# Started TaskSchedulerApplication in x.xxx seconds
# Task Scheduler Service started on port 8082
```

### 4.5 验证后端服务

```powershell
# 测试 Gateway (健康检查)
curl http://localhost:8000/actuator/health

# 测试 Knowledge QA Service
curl http://localhost:8081/actuator/health

# 测试 Task Scheduler Service  
curl http://localhost:8082/actuator/health

# 验证 Nacos 服务注册
# 打开浏览器访问: http://localhost:8848/nacos
# 用户名/密码: nacos/nacos
# 在"服务管理 > 服务列表"应看到已注册的服务
```

---

## 5. 前端启动

### 5.1 安装依赖 (Terminal 6)

```powershell
# 进入前端目录
cd frontend/admin-portal

# 安装依赖 (首次需要)
npm install

# 如果网络慢，可以使用镜像
# npm install --registry=https://registry.npmmirror.com
```

### 5.2 启动开发服务器

```powershell
# 启动开发服务器
npm run dev

# 预期输出:
#  VITE v4.x.x  ready in xxx ms
#  ➜  Local:   http://localhost:5173/
#  ➜  Network: http://192.168.x.x:5173/
```

### 5.3 验证前端

```
打开浏览器访问: http://localhost:5173

默认登录账号:
- 用户名: admin
- 密码:   admin123
```

---

## 6. 监控日志系统启动

### 6.1 启动 Prometheus + Grafana 监控栈

```powershell
# 进入监控配置目录
cd infrastructure/monitoring

# 启动监控服务
docker-compose -f docker-compose.monitoring.yml up -d

# 等待服务启动
Start-Sleep -Seconds 60

# 检查状态
docker-compose -f docker-compose.monitoring.yml ps
```

### 6.2 监控服务说明

| 服务 | 端口 | 用途 | 访问地址 |
|------|------|------|---------|
| Prometheus | 9090 | 指标采集 | http://localhost:9090 |
| Grafana | 3000 | 可视化面板 | http://localhost:3000 |
| Alertmanager | 9093 | 告警管理 | http://localhost:9093 |
| Loki | 3100 | 日志聚合 | http://localhost:3100 |
| Node Exporter | 9100 | 主机指标 | http://localhost:9100 |
| MySQL Exporter | 9104 | MySQL 指标 | http://localhost:9104 |
| Redis Exporter | 9121 | Redis 指标 | http://localhost:9121 |

### 6.3 Grafana 配置

```
访问地址: http://localhost:3000

默认账号:
- 用户名: admin
- 密码:   admin123

预置 Dashboard:
- JVM Monitoring (Java 应用监控)
- MySQL Overview (数据库监控)
- Redis Overview (缓存监控)
- Node Exporter (主机监控)
```

### 6.4 日志系统 (ELK Stack)

```powershell
# 已在基础设施中启动，验证服务:

# Elasticsearch
curl http://localhost:9200/_cluster/health

# Kibana (日志查询界面)
# 打开浏览器访问: http://localhost:5601
```

### 6.5 Skywalking APM (链路追踪)

```
访问地址: http://localhost:8080

功能:
- 分布式链路追踪
- 服务拓扑图
- 性能分析
```

---

## 7. 服务验证

### 7.1 完整功能测试

```powershell
# ===== Test 1: 用户登录 =====
$response = Invoke-RestMethod -Uri "http://localhost:8000/api/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"username":"admin","password":"admin123"}'

$TOKEN = $response.data.token
Write-Host "Token: $TOKEN"

# ===== Test 2: 上传文档 =====
# 创建测试文件
"人工智能（Artificial Intelligence，AI）是计算机科学的一个分支，致力于开发能够执行通常需要人类智能的任务的系统。" | Out-File -FilePath sample.txt -Encoding UTF8

# 上传文档 (使用 curl)
curl -X POST "http://localhost:8000/api/documents/upload" `
  -H "Authorization: Bearer $TOKEN" `
  -F "file=@sample.txt" `
  -F "title=AI Introduction"

# ===== Test 3: 智能问答 =====
$qaResponse = Invoke-RestMethod -Uri "http://localhost:8000/api/qa/ask" `
  -Method POST `
  -ContentType "application/json" `
  -Headers @{Authorization = "Bearer $TOKEN"} `
  -Body '{"question":"什么是人工智能？"}'

Write-Host "AI 回答: $($qaResponse.data.answer)"

# ===== Test 4: 创建定时任务 =====
Invoke-RestMethod -Uri "http://localhost:8000/api/tasks/create" `
  -Method POST `
  -ContentType "application/json" `
  -Headers @{Authorization = "Bearer $TOKEN"} `
  -Body '{
    "name": "Daily Report",
    "description": "Generate daily report",
    "type": "SCHEDULED",
    "schedule": "0 0 9 * * ?"
  }'
```

### 7.2 服务健康检查脚本

```powershell
# 一键检查所有服务
Write-Host "`n========== 服务健康检查 ==========`n" -ForegroundColor Cyan

$services = @(
    @{Name="MySQL";           Url="";                                       Check="docker exec enterprise-mysql mysqladmin ping -h localhost -uroot -proot123"},
    @{Name="Redis";           Url="";                                       Check="docker exec enterprise-redis redis-cli -a redis123 ping"},
    @{Name="Nacos";           Url="http://localhost:8848/nacos/"},
    @{Name="RabbitMQ";        Url="http://localhost:15672"},
    @{Name="MinIO";           Url="http://localhost:9001"},
    @{Name="Milvus";          Url="http://localhost:9091/healthz"},
    @{Name="Elasticsearch";   Url="http://localhost:9200/_cluster/health"},
    @{Name="Embedding Svc";   Url="http://localhost:8001/health"},
    @{Name="LLM Service";     Url="http://localhost:8002/health"},
    @{Name="Gateway";         Url="http://localhost:8000/actuator/health"},
    @{Name="Knowledge QA";    Url="http://localhost:8081/actuator/health"},
    @{Name="Task Scheduler";  Url="http://localhost:8082/actuator/health"},
    @{Name="Frontend";        Url="http://localhost:5173"},
    @{Name="Prometheus";      Url="http://localhost:9090/-/healthy"},
    @{Name="Grafana";         Url="http://localhost:3000/api/health"}
)

foreach ($svc in $services) {
    try {
        if ($svc.Check) {
            $result = Invoke-Expression $svc.Check 2>&1
            $status = if ($LASTEXITCODE -eq 0) { "✅ Running" } else { "❌ Failed" }
        } else {
            $null = Invoke-WebRequest -Uri $svc.Url -TimeoutSec 5 -UseBasicParsing
            $status = "✅ Running"
        }
    } catch {
        $status = "❌ Not Available"
    }
    Write-Host "$($svc.Name.PadRight(18)) : $status"
}
```

---

## 8. 常见问题排查

### 8.1 MySQL 无法启动

```powershell
# 查看日志
docker-compose logs mysql

# 解决方案 1: 端口被占用
netstat -ano | findstr :3306
# 停止占用端口的进程

# 解决方案 2: 清理重建
docker-compose down -v
docker-compose up -d mysql
```

### 8.2 Nacos 启动失败

```powershell
# Nacos 依赖 MySQL，确保 MySQL 已就绪
docker-compose logs nacos

# 重启 Nacos
docker-compose restart nacos
docker-compose logs -f nacos  # 观察日志

# 常见原因: MySQL 连接超时，等待后重试
```

### 8.3 Milvus 无法连接

```powershell
# 检查依赖服务
docker-compose logs milvus
docker-compose logs etcd
docker-compose logs minio

# 重启向量数据库
docker-compose restart etcd minio
Start-Sleep -Seconds 10
docker-compose restart milvus
```

### 8.4 后端服务无法连接 Nacos

```powershell
# 检查 Nacos 是否真正就绪
curl http://localhost:8848/nacos/v1/ns/instance/list?serviceName=gateway-service

# 确认环境变量正确
echo $env:NACOS_SERVER_ADDR

# 检查防火墙
# Windows Defender 防火墙可能阻止连接
```

### 8.5 AI 服务 API Key 错误

```powershell
# 检查环境变量
echo $env:ANTHROPIC_API_KEY
echo $env:OPENAI_API_KEY

# 重新设置
$env:ANTHROPIC_API_KEY = "sk-ant-your-actual-key"
$env:OPENAI_API_KEY = "sk-your-actual-key"

# 重启 Python 服务
# Ctrl+C 停止后重新运行 python main.py
```

### 8.6 前端无法连接后端

```powershell
# 检查 Gateway 是否运行
curl http://localhost:8000/actuator/health

# 检查 CORS 配置 (在 gateway-service/application.yml)

# 检查前端代理配置 (vite.config.ts)
```

### 8.7 Docker 内存不足

```
错误信息: "Container killed due to OOM"

解决方案:
1. 打开 Docker Desktop
2. Settings → Resources
3. 将 Memory 调整为 8GB 以上
4. 点击 Apply & Restart
```

---

## 9. 服务端口一览

### 9.1 基础设施服务

| 服务 | 端口 | 用户名/密码 |
|------|------|------------|
| MySQL | 3306 | root / root123 |
| Redis | 6379 | - / redis123 |
| Nacos | 8848 | nacos / nacos |
| RabbitMQ | 5672 (AMQP), 15672 (UI) | admin / admin123 |
| MinIO | 9000 (API), 9001 (UI) | minioadmin / minioadmin123 |
| Milvus | 19530 (gRPC), 9091 (HTTP) | - |
| Etcd | 2379 | - |
| Elasticsearch | 9200, 9300 | - |
| Logstash | 5044, 5000, 9600 | - |
| Kibana | 5601 | - |
| Skywalking OAP | 11800, 12800 | - |
| Skywalking UI | 8080 | - |

### 9.2 应用服务

| 服务 | 端口 | 说明 |
|------|------|------|
| Gateway Service | 8000 | API 网关 |
| Knowledge QA Service | 8081 | 知识问答服务 |
| Task Scheduler Service | 8082 | 任务调度服务 |
| Embedding Service | 8001 | 向量化服务 (Python) |
| LLM Service | 8002 | 大模型服务 (Python) |
| Frontend | 5173 | React 前端 |

### 9.3 监控服务

| 服务 | 端口 | 说明 |
|------|------|------|
| Prometheus | 9090 | 指标收集 |
| Grafana | 3000 | 可视化 (admin/admin123) |
| Alertmanager | 9093 | 告警管理 |
| Loki | 3100 | 日志聚合 |
| Node Exporter | 9100 | 主机指标 |
| MySQL Exporter | 9104 | MySQL 指标 |
| Redis Exporter | 9121 | Redis 指标 |

---

## 10. 完全重置

### 10.1 停止所有服务

```powershell
# 停止前端 (Ctrl+C)
# 停止后端 Java 服务 (Ctrl+C)
# 停止 Python AI 服务 (Ctrl+C)

# 停止监控服务
cd infrastructure/monitoring
docker-compose -f docker-compose.monitoring.yml down -v

# 停止基础设施
cd ../docker
docker-compose down -v
```

### 10.2 清理所有数据

```powershell
# 清理 Docker volumes
docker volume prune -f

# 清理前端构建
cd frontend/admin-portal
Remove-Item -Recurse -Force node_modules, dist -ErrorAction SilentlyContinue

# 清理后端构建
cd ../../backend
mvn clean

# 清理 Python 虚拟环境
cd ../ai-services
Remove-Item -Recurse -Force venv -ErrorAction SilentlyContinue
```

### 10.3 重新开始

从 [第 2 节](#2-基础设施启动) 开始按步骤重新启动。

---

## 🎯 快速启动脚本

### 一键启动脚本 (start-all.ps1)

```powershell
# 保存为 start-all.ps1，放在项目根目录

Write-Host "🚀 MindFlow 启动中..." -ForegroundColor Cyan

# 1. 启动基础设施
Write-Host "`n[1/4] 启动基础设施..." -ForegroundColor Yellow
Set-Location infrastructure/docker
docker-compose up -d
Start-Sleep -Seconds 120

# 2. 启动监控
Write-Host "`n[2/4] 启动监控系统..." -ForegroundColor Yellow
Set-Location ../monitoring
docker-compose -f docker-compose.monitoring.yml up -d
Start-Sleep -Seconds 30

# 3. 启动 AI 服务 (后台)
Write-Host "`n[3/4] 启动 AI 服务..." -ForegroundColor Yellow
Set-Location ../../ai-services/embedding-service
Start-Process -FilePath "python" -ArgumentList "main.py" -WindowStyle Minimized
Set-Location ../llm-service
Start-Process -FilePath "python" -ArgumentList "main.py" -WindowStyle Minimized
Start-Sleep -Seconds 20

# 4. 提示手动启动 Java 和前端
Write-Host "`n[4/4] 请手动启动 Java 后端和前端" -ForegroundColor Yellow
Write-Host @"

请在新的终端窗口中分别执行:

Terminal 1 - Gateway:
  cd backend/gateway-service; mvn spring-boot:run

Terminal 2 - Knowledge QA:  
  cd backend/knowledge-qa-service; mvn spring-boot:run

Terminal 3 - Task Scheduler:
  cd backend/task-scheduler-service; mvn spring-boot:run

Terminal 4 - Frontend:
  cd frontend/admin-portal; npm run dev

"@ -ForegroundColor White

Write-Host "✅ 基础设施和 AI 服务已启动!" -ForegroundColor Green
```

---

## 📚 更多资源

- [README.md](./README.md) - 项目完整文档
- [DESIGN.md](./design.md) - 架构设计文档
- [PROJECT_SUMMARY.md](./PROJECT_SUMMARY.md) - 项目总结

---

Happy Coding! 🚀
