# Kubernetes Deployment Guide for MindFlow

## 📋 Prerequisites

- Kubernetes cluster (v1.24+)
- kubectl configured
- Nginx Ingress Controller installed
- StorageClass `standard` available (or modify storage class in yamls)

## 🗂 Directory Structure

```
kubernetes/
├── namespace.yaml          # Namespace, ResourceQuota, LimitRange
├── configmaps/
│   └── app-config.yaml    # Application configurations
├── secrets/
│   └── app-secrets.yaml   # Sensitive credentials (MODIFY BEFORE DEPLOY!)
├── deployments/
│   ├── mysql.yaml         # MySQL StatefulSet
│   ├── redis.yaml         # Redis StatefulSet
│   ├── rabbitmq.yaml      # RabbitMQ StatefulSet
│   ├── minio.yaml         # MinIO StatefulSet
│   ├── nacos.yaml         # Nacos Service Discovery
│   ├── milvus.yaml        # Milvus Vector Database
│   ├── ai-services.yaml   # LLM & Embedding Services
│   ├── gateway-service.yaml
│   ├── knowledge-qa-service.yaml
│   ├── task-scheduler-service.yaml
│   └── admin-portal.yaml
├── services/
│   ├── app-services.yaml  # Application services
│   └── infra-services.yaml # Infrastructure services
├── ingress.yaml           # Ingress configuration
├── hpa.yaml               # Horizontal Pod Autoscalers
├── pdb.yaml               # Pod Disruption Budgets
├── deploy.sh              # Deployment script
└── README.md              # This file
```

## 🚀 Quick Start

### 1. Configure Secrets

**Important:** Edit `secrets/app-secrets.yaml` with your actual credentials before deploying!

```bash
# Edit secrets
vim secrets/app-secrets.yaml
```

### 2. Deploy

```bash
# Make deploy script executable
chmod +x deploy.sh

# Deploy all resources
./deploy.sh enterprise-ai apply

# Check status
./deploy.sh enterprise-ai status
```

### 3. Configure DNS

Add DNS records pointing to your Ingress controller's external IP:
- `ai-platform.example.com` → Ingress IP
- `ai-platform-mgmt.example.com` → Ingress IP (optional, for management)

## 📝 Manual Deployment

If you prefer manual deployment:

```bash
# Create namespace
kubectl apply -f namespace.yaml

# Apply secrets and configmaps
kubectl apply -f secrets/
kubectl apply -f configmaps/

# Deploy infrastructure
kubectl apply -f deployments/mysql.yaml
kubectl apply -f deployments/redis.yaml
kubectl apply -f deployments/rabbitmq.yaml
kubectl apply -f deployments/minio.yaml
kubectl apply -f deployments/nacos.yaml
kubectl apply -f deployments/milvus.yaml
kubectl apply -f services/infra-services.yaml

# Wait for infrastructure to be ready
kubectl wait --for=condition=ready pod -l app=mysql -n enterprise-ai --timeout=180s

# Deploy applications
kubectl apply -f deployments/ai-services.yaml
kubectl apply -f deployments/gateway-service.yaml
kubectl apply -f deployments/knowledge-qa-service.yaml
kubectl apply -f deployments/task-scheduler-service.yaml
kubectl apply -f deployments/admin-portal.yaml
kubectl apply -f services/app-services.yaml

# Apply HPA and PDB
kubectl apply -f hpa.yaml
kubectl apply -f pdb.yaml

# Configure ingress
kubectl apply -f ingress.yaml
```

## 🔧 Configuration

### Environment Variables

All application configurations are managed through:
- `configmaps/app-config.yaml` - Non-sensitive configs
- `secrets/app-secrets.yaml` - Sensitive credentials

### Resource Limits

Default resource limits are defined in:
- `namespace.yaml` (LimitRange for defaults)
- Individual deployment files

### Scaling

Horizontal Pod Autoscalers are configured in `hpa.yaml` for:
- gateway-service: 2-10 replicas
- knowledge-qa-service: 2-8 replicas
- admin-portal: 2-6 replicas

## 🔍 Monitoring

### Check Pod Status

```bash
kubectl get pods -n enterprise-ai
kubectl describe pod <pod-name> -n enterprise-ai
kubectl logs <pod-name> -n enterprise-ai
```

### Check Services

```bash
kubectl get services -n enterprise-ai
kubectl get endpoints -n enterprise-ai
```

### Check HPA

```bash
kubectl get hpa -n enterprise-ai
kubectl describe hpa gateway-service-hpa -n enterprise-ai
```

## 🧹 Cleanup

```bash
# Delete all resources
./deploy.sh enterprise-ai delete

# Or manually
kubectl delete namespace enterprise-ai
```

## ⚠️ Production Considerations

1. **Secrets Management**: Use external secret managers (Vault, AWS Secrets Manager)
2. **Storage**: Configure appropriate StorageClass for your cloud provider
3. **Networking**: Configure NetworkPolicies for pod-to-pod communication
4. **Monitoring**: Add Prometheus/Grafana for metrics
5. **Logging**: Add EFK/Loki stack for centralized logging
6. **Backup**: Configure database backup strategies
7. **TLS**: Enable TLS in Ingress with cert-manager

## 🔗 Service Endpoints

| Service | Internal URL | Port |
|---------|-------------|------|
| Gateway | gateway-service:8080 | 8080 |
| Knowledge QA | knowledge-qa-service:8081 | 8081 |
| Task Scheduler | task-scheduler-service:8083 | 8083 |
| LLM Service | llm-service:8000 | 8000 |
| Embedding Service | embedding-service:8001 | 8001 |
| MySQL | mysql:3306 | 3306 |
| Redis | redis:6379 | 6379 |
| RabbitMQ | rabbitmq:5672 | 5672/15672 |
| MinIO | minio:9000 | 9000/9001 |
| Nacos | nacos:8848 | 8848 |
| Milvus | milvus:19530 | 19530 |
