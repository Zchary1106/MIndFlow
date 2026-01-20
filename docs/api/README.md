# API 文档

## 概述

MindFlow 提供 RESTful API 接口，本目录包含完整的 API 文档。

## 文件说明

- `openapi.yaml` - OpenAPI 3.0 规范的完整 API 文档

## 查看 API 文档

### 方式 1: Swagger UI (在线查看)

启动后端服务后，访问 Swagger UI：
```
http://localhost:8081/swagger-ui/index.html
```

### 方式 2: 使用 Swagger Editor

1. 打开 [Swagger Editor](https://editor.swagger.io/)
2. 复制 `openapi.yaml` 内容粘贴到编辑器

### 方式 3: VS Code 插件

安装 VS Code 插件 `OpenAPI (Swagger) Editor`，直接预览 yaml 文件。

### 方式 4: 本地 Swagger UI

```bash
# 使用 Docker 运行 Swagger UI
docker run -p 8080:8080 \
  -e SWAGGER_JSON=/api/openapi.yaml \
  -v $(pwd):/api \
  swaggerapi/swagger-ui
```

然后访问 http://localhost:8080

## API 概览

### 认证接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| POST | /api/auth/register | 用户注册 |
| POST | /api/auth/logout | 用户登出 |
| POST | /api/auth/refresh | 刷新 Token |

### 文档管理

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/documents | 获取文档列表 |
| POST | /api/documents/upload | 上传文档 |
| GET | /api/documents/{id} | 获取文档详情 |
| DELETE | /api/documents/{id} | 删除文档 |

### 智能问答

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/qa/ask | 智能问答 |
| POST | /api/qa/stream | 流式问答 (SSE) |
| GET | /api/qa/history | 问答历史 |
| GET | /api/qa/conversation/{id} | 会话详情 |

### 任务调度

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/tasks | 任务列表 |
| POST | /api/tasks | 创建任务 |
| GET | /api/tasks/{id} | 任务详情 |
| POST | /api/tasks/{id}/execute | 执行任务 |
| POST | /api/tasks/{id}/pause | 暂停任务 |
| POST | /api/tasks/{id}/resume | 恢复任务 |

### 用户管理

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/users/me | 获取当前用户 |
| PUT | /api/users/me | 更新用户信息 |
| PUT | /api/users/me/password | 修改密码 |

### 系统管理

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/system/stats | 系统统计 |
| GET | /api/system/health | 健康检查 |

## 认证方式

所有需要认证的接口，请在 HTTP Header 中携带 JWT Token：

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

## 响应格式

### 成功响应

```json
{
  "code": 200,
  "message": "success",
  "data": {
    // 响应数据
  },
  "timestamp": 1704355200000
}
```

### 错误响应

```json
{
  "code": 400,
  "message": "参数错误",
  "errors": [
    "username 不能为空",
    "password 长度至少 6 位"
  ],
  "timestamp": 1704355200000
}
```

## 错误码

| Code | 说明 |
|------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未授权（Token 无效或过期） |
| 403 | 禁止访问（权限不足） |
| 404 | 资源不存在 |
| 429 | 请求过于频繁 |
| 500 | 服务器内部错误 |
