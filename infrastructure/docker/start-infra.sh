#!/bin/bash
# =============================================================================
# MindFlow 基础设施启动脚本
# =============================================================================

set -e

COMPOSE_FILE="docker-compose.infra.yml"
PROJECT_NAME="mindflow"

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

print_banner() {
    echo -e "${BLUE}"
    echo "  __  __ _           _ _____ _               "
    echo " |  \/  (_)_ __   __| |  ___| | _____      __"
    echo " | |\/| | | '_ \ / _\` | |_  | |/ _ \ \ /\ / /"
    echo " | |  | | | | | | (_| |  _| | | (_) \ V  V / "
    echo " |_|  |_|_|_| |_|\__,_|_|   |_|\___/ \_/\_/  "
    echo -e "${NC}"
    echo "  Infrastructure Management Script"
    echo "  ================================="
    echo ""
}

show_help() {
    echo "Usage: $0 [command]"
    echo ""
    echo "Commands:"
    echo "  start       启动所有基础服务"
    echo "  start-all   启动所有服务 (包含监控)"
    echo "  stop        停止所有服务"
    echo "  restart     重启所有服务"
    echo "  status      查看服务状态"
    echo "  logs        查看所有日志"
    echo "  logs <svc>  查看指定服务日志"
    echo "  clean       停止并删除所有容器和数据"
    echo "  help        显示帮助信息"
    echo ""
    echo "Examples:"
    echo "  $0 start              # 启动核心服务"
    echo "  $0 start-all          # 启动所有服务 (含ELK, SkyWalking)"
    echo "  $0 logs mysql         # 查看 MySQL 日志"
    echo "  $0 logs -f nacos      # 实时查看 Nacos 日志"
}

start_services() {
    echo -e "${GREEN}>>> 启动 MindFlow 基础设施服务...${NC}"
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME up -d
    echo ""
    echo -e "${GREEN}✅ 服务启动完成!${NC}"
    show_access_info
}

start_all_services() {
    echo -e "${GREEN}>>> 启动所有服务 (包含监控)...${NC}"
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring up -d
    echo ""
    echo -e "${GREEN}✅ 所有服务启动完成!${NC}"
    show_access_info
    echo ""
    echo -e "${YELLOW}监控服务:${NC}"
    echo "  - Kibana:      http://localhost:5601"
    echo "  - SkyWalking:  http://localhost:8080"
}

stop_services() {
    echo -e "${YELLOW}>>> 停止所有服务...${NC}"
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring down
    echo -e "${GREEN}✅ 服务已停止${NC}"
}

restart_services() {
    echo -e "${YELLOW}>>> 重启所有服务...${NC}"
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME restart
    echo -e "${GREEN}✅ 服务已重启${NC}"
}

show_status() {
    echo -e "${BLUE}>>> 服务状态:${NC}"
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME ps
}

show_logs() {
    if [ -z "$1" ]; then
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME logs -f --tail=100
    else
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME logs -f --tail=100 $@
    fi
}

clean_all() {
    echo -e "${RED}>>> 警告: 这将删除所有容器和数据卷!${NC}"
    read -p "确认继续? (y/N) " confirm
    if [ "$confirm" = "y" ] || [ "$confirm" = "Y" ]; then
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring down -v
        echo -e "${GREEN}✅ 清理完成${NC}"
    else
        echo "已取消"
    fi
}

show_access_info() {
    echo ""
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}       服务访问信息${NC}"
    echo -e "${BLUE}========================================${NC}"
    echo ""
    echo -e "${YELLOW}核心服务:${NC}"
    echo "  - MySQL:       localhost:3306  (root / root123)"
    echo "  - Redis:       localhost:6379  (密码: redis123)"
    echo "  - Nacos:       http://localhost:8848/nacos  (nacos / nacos)"
    echo "  - RabbitMQ:    http://localhost:15672  (admin / admin123)"
    echo "  - MinIO:       http://localhost:9001  (minioadmin / minioadmin123)"
    echo "  - Milvus:      localhost:19530"
    echo "  - Nginx:       http://localhost:80"
    echo ""
    echo -e "${YELLOW}等待服务就绪...${NC}"
    echo "  MySQL 和 Nacos 可能需要 30-60 秒完成初始化"
    echo ""
}

# 主程序
print_banner

case "$1" in
    start)
        start_services
        ;;
    start-all)
        start_all_services
        ;;
    stop)
        stop_services
        ;;
    restart)
        restart_services
        ;;
    status)
        show_status
        ;;
    logs)
        shift
        show_logs $@
        ;;
    clean)
        clean_all
        ;;
    help|--help|-h)
        show_help
        ;;
    *)
        show_help
        exit 1
        ;;
esac
