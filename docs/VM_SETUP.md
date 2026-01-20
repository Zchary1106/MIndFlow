# MindFlow VM 基础设施安装指南

## VM 信息
- **IP 地址**: 104.43.56.15
- **用户**: azureuser

## 需要开放的端口

| 端口 | 服务 | 用途 |
|------|------|------|
| 3306 | MySQL | 数据库连接 |
| 6379 | Redis | 缓存连接 |
| 8848 | Nacos | 配置中心 HTTP |
| 9848 | Nacos | gRPC 通信 |
| 5672 | RabbitMQ | AMQP 消息队列 |
| 15672 | RabbitMQ | 管理界面 (可选) |
| 9000 | MinIO | 对象存储 API |
| 9001 | MinIO | 管理界面 (可选) |
| 19530 | Milvus | 向量数据库 |

---

## 安装命令

### 1. MySQL
```bash
docker run -d \
  --name mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=971106 \
  -e MYSQL_DATABASE=mindflow \
  -v mysql_data:/var/lib/mysql \
  mysql:8.0
```

### 2. Redis
```bash
docker run -d \
  --name redis \
  -p 6379:6379 \
  -v redis_data:/data \
  redis:7-alpine
```

### 3. Nacos (配置中心/服务注册)
```bash
docker run -d \
  --name nacos \
  -p 8848:8848 \
  -p 9848:9848 \
  -e MODE=standalone \
  -e NACOS_AUTH_ENABLE=false \
  nacos/nacos-server:v2.2.3
```

### 4. RabbitMQ (消息队列)
```bash
docker run -d \
  --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=admin \
  -e RABBITMQ_DEFAULT_PASS=admin123 \
  rabbitmq:3-management
```

### 5. MinIO (对象存储)
```bash
docker run -d \
  --name minio \
  -p 9000:9000 \
  -p 9001:9001 \
  -e MINIO_ROOT_USER=admin \
  -e MINIO_ROOT_PASSWORD=admin123 \
  -v minio_data:/data \
  minio/minio server /data --console-address ":9001"
```

### 6. Milvus (向量数据库)
```bash
# 下载 docker-compose 文件
wget https://github.com/milvus-io/milvus/releases/download/v2.3.3/milvus-standalone-docker-compose.yml -O docker-compose.yml

# 启动 Milvus
docker-compose up -d
```

---

## 一键安装脚本

将以下内容保存为 `install-all.sh` 并执行：

```bash
#!/bin/bash

echo "=== Installing MindFlow Infrastructure ==="

# MySQL
echo "Installing MySQL..."
docker run -d \
  --name mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=971106 \
  -e MYSQL_DATABASE=mindflow \
  -v mysql_data:/var/lib/mysql \
  mysql:8.0

# Redis
echo "Installing Redis..."
docker run -d \
  --name redis \
  -p 6379:6379 \
  -v redis_data:/data \
  redis:7-alpine

# Nacos
echo "Installing Nacos..."
docker run -d \
  --name nacos \
  -p 8848:8848 \
  -p 9848:9848 \
  -e MODE=standalone \
  -e NACOS_AUTH_ENABLE=false \
  nacos/nacos-server:v2.2.3

# RabbitMQ
echo "Installing RabbitMQ..."
docker run -d \
  --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=admin \
  -e RABBITMQ_DEFAULT_PASS=admin123 \
  rabbitmq:3-management

# MinIO
echo "Installing MinIO..."
docker run -d \
  --name minio \
  -p 9000:9000 \
  -p 9001:9001 \
  -e MINIO_ROOT_USER=admin \
  -e MINIO_ROOT_PASSWORD=admin123 \
  -v minio_data:/data \
  minio/minio server /data --console-address ":9001"

echo "=== Installation Complete ==="
echo "Waiting for services to start..."
sleep 10
docker ps

echo ""
echo "=== Service URLs ==="
echo "MySQL:    104.43.56.15:3306 (root/971106)"
echo "Redis:    104.43.56.15:6379"
echo "Nacos:    http://104.43.56.15:8848/nacos"
echo "RabbitMQ: http://104.43.56.15:15672 (admin/admin123)"
echo "MinIO:    http://104.43.56.15:9001 (admin/admin123)"
```

---

## 验证安装

```bash
# 检查所有容器状态
docker ps

# 检查各服务日志
docker logs mysql
docker logs redis
docker logs nacos
docker logs rabbitmq
docker logs minio
```

---

## 服务访问地址

| 服务 | URL | 账号/密码 |
|------|-----|----------|
| Nacos | http://104.43.56.15:8848/nacos | nacos/nacos |
| RabbitMQ | http://104.43.56.15:15672 | admin/admin123 |
| MinIO | http://104.43.56.15:9001 | admin/admin123 |
| MySQL | 104.43.56.15:3306 | root/971106 |
| Redis | 104.43.56.15:6379 | (无密码) |

---

## 停止/删除服务

```bash
# 停止所有服务
docker stop mysql redis nacos rabbitmq minio

# 删除所有容器
docker rm mysql redis nacos rabbitmq minio

# 删除所有数据卷 (谨慎操作!)
docker volume rm mysql_data redis_data minio_data
```
