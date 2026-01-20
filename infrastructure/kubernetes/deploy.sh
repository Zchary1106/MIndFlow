#!/bin/bash
# Kubernetes Deployment Script for MindFlow
# Usage: ./deploy.sh [namespace] [action]
# Actions: apply, delete, status

set -e

NAMESPACE=${1:-enterprise-ai}
ACTION=${2:-apply}
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
K8S_DIR="${SCRIPT_DIR}"

echo "================================================"
echo "MindFlow - Kubernetes Deployment"
echo "================================================"
echo "Namespace: ${NAMESPACE}"
echo "Action: ${ACTION}"
echo ""

# Function to wait for pods to be ready
wait_for_pods() {
    local label=$1
    local timeout=${2:-300}
    echo "Waiting for pods with label '${label}' to be ready..."
    kubectl wait --for=condition=ready pod -l "${label}" -n "${NAMESPACE}" --timeout="${timeout}s" 2>/dev/null || true
}

# Function to check if namespace exists
check_namespace() {
    if ! kubectl get namespace "${NAMESPACE}" &>/dev/null; then
        echo "Creating namespace ${NAMESPACE}..."
        kubectl apply -f "${K8S_DIR}/namespace.yaml"
    fi
}

apply_resources() {
    echo "Step 1: Creating namespace and configmaps..."
    kubectl apply -f "${K8S_DIR}/namespace.yaml"
    kubectl apply -f "${K8S_DIR}/secrets/app-secrets.yaml"
    kubectl apply -f "${K8S_DIR}/configmaps/app-config.yaml"
    echo ""

    echo "Step 2: Deploying infrastructure services..."
    kubectl apply -f "${K8S_DIR}/deployments/mysql.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/redis.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/rabbitmq.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/minio.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/nacos.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/milvus.yaml"
    kubectl apply -f "${K8S_DIR}/services/infra-services.yaml"
    echo ""

    echo "Waiting for infrastructure to be ready..."
    wait_for_pods "app=mysql" 180
    wait_for_pods "app=redis" 60
    wait_for_pods "app=rabbitmq" 120
    wait_for_pods "app=minio" 60
    wait_for_pods "app=nacos" 180
    echo ""

    echo "Step 3: Deploying application services..."
    kubectl apply -f "${K8S_DIR}/deployments/ai-services.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/gateway-service.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/knowledge-qa-service.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/task-scheduler-service.yaml"
    kubectl apply -f "${K8S_DIR}/deployments/admin-portal.yaml"
    kubectl apply -f "${K8S_DIR}/services/app-services.yaml"
    echo ""

    echo "Step 4: Applying HPA and PDB..."
    kubectl apply -f "${K8S_DIR}/hpa.yaml"
    kubectl apply -f "${K8S_DIR}/pdb.yaml"
    echo ""

    echo "Step 5: Configuring Ingress..."
    kubectl apply -f "${K8S_DIR}/ingress.yaml"
    echo ""

    echo "Deployment completed!"
}

delete_resources() {
    echo "Deleting all resources in namespace ${NAMESPACE}..."
    kubectl delete -f "${K8S_DIR}/ingress.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/hpa.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/pdb.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/services/app-services.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/services/infra-services.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/deployments/" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/configmaps/app-config.yaml" --ignore-not-found
    kubectl delete -f "${K8S_DIR}/secrets/app-secrets.yaml" --ignore-not-found
    echo ""
    read -p "Delete namespace ${NAMESPACE}? (y/N): " confirm
    if [[ $confirm =~ ^[Yy]$ ]]; then
        kubectl delete namespace "${NAMESPACE}"
    fi
    echo "Deletion completed!"
}

show_status() {
    echo "Namespace: ${NAMESPACE}"
    echo ""
    echo "=== Pods ==="
    kubectl get pods -n "${NAMESPACE}" -o wide
    echo ""
    echo "=== Services ==="
    kubectl get services -n "${NAMESPACE}"
    echo ""
    echo "=== Deployments ==="
    kubectl get deployments -n "${NAMESPACE}"
    echo ""
    echo "=== StatefulSets ==="
    kubectl get statefulsets -n "${NAMESPACE}"
    echo ""
    echo "=== Ingress ==="
    kubectl get ingress -n "${NAMESPACE}"
    echo ""
    echo "=== HPA ==="
    kubectl get hpa -n "${NAMESPACE}"
}

case ${ACTION} in
    apply)
        check_namespace
        apply_resources
        show_status
        ;;
    delete)
        delete_resources
        ;;
    status)
        show_status
        ;;
    *)
        echo "Unknown action: ${ACTION}"
        echo "Usage: $0 [namespace] [apply|delete|status]"
        exit 1
        ;;
esac
