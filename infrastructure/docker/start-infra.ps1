# =============================================================================
# MindFlow 基础设施启动脚本 (Windows PowerShell)
# =============================================================================

param(
    [Parameter(Position=0)]
    [string]$Command = "help",
    
    [Parameter(Position=1, ValueFromRemainingArguments=$true)]
    [string[]]$Args
)

$COMPOSE_FILE = "docker-compose.infra.yml"
$PROJECT_NAME = "mindflow"

function Show-Banner {
    Write-Host ""
    Write-Host "  __  __ _           _ _____ _               " -ForegroundColor Cyan
    Write-Host " |  \/  (_)_ __   __| |  ___| | _____      __" -ForegroundColor Cyan
    Write-Host " | |\/| | | '_ \ / _`` | |_  | |/ _ \ \ /\ / /" -ForegroundColor Cyan
    Write-Host " | |  | | | | | | (_| |  _| | | (_) \ V  V / " -ForegroundColor Cyan
    Write-Host " |_|  |_|_|_| |_|\__,_|_|   |_|\___/ \_/\_/  " -ForegroundColor Cyan
    Write-Host ""
    Write-Host "  Infrastructure Management Script (Windows)" -ForegroundColor White
    Write-Host "  ==========================================" -ForegroundColor White
    Write-Host ""
}

function Show-Help {
    Write-Host "Usage: .\start-infra.ps1 [command]" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Commands:"
    Write-Host "  start       启动所有基础服务"
    Write-Host "  start-all   启动所有服务 (包含监控)"
    Write-Host "  stop        停止所有服务"
    Write-Host "  restart     重启所有服务"
    Write-Host "  status      查看服务状态"
    Write-Host "  logs        查看所有日志"
    Write-Host "  logs <svc>  查看指定服务日志"
    Write-Host "  clean       停止并删除所有容器和数据"
    Write-Host "  help        显示帮助信息"
    Write-Host ""
    Write-Host "Examples:" -ForegroundColor Green
    Write-Host "  .\start-infra.ps1 start              # 启动核心服务"
    Write-Host "  .\start-infra.ps1 start-all          # 启动所有服务"
    Write-Host "  .\start-infra.ps1 logs mysql         # 查看 MySQL 日志"
}

function Show-AccessInfo {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host "       服务访问信息" -ForegroundColor Cyan
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "核心服务:" -ForegroundColor Yellow
    Write-Host "  - MySQL:       localhost:3306  (root / root123)"
    Write-Host "  - Redis:       localhost:6379  (密码: redis123)"
    Write-Host "  - Nacos:       http://localhost:8848/nacos  (nacos / nacos)"
    Write-Host "  - RabbitMQ:    http://localhost:15672  (admin / admin123)"
    Write-Host "  - MinIO:       http://localhost:9001  (minioadmin / minioadmin123)"
    Write-Host "  - Milvus:      localhost:19530"
    Write-Host "  - Nginx:       http://localhost:80"
    Write-Host ""
    Write-Host "等待服务就绪..." -ForegroundColor Yellow
    Write-Host "  MySQL 和 Nacos 可能需要 30-60 秒完成初始化"
    Write-Host ""
}

function Start-Services {
    Write-Host ">>> 启动 MindFlow 基础设施服务..." -ForegroundColor Green
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME up -d
    Write-Host ""
    Write-Host "✅ 服务启动完成!" -ForegroundColor Green
    Show-AccessInfo
}

function Start-AllServices {
    Write-Host ">>> 启动所有服务 (包含监控)..." -ForegroundColor Green
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring up -d
    Write-Host ""
    Write-Host "✅ 所有服务启动完成!" -ForegroundColor Green
    Show-AccessInfo
    Write-Host ""
    Write-Host "监控服务:" -ForegroundColor Yellow
    Write-Host "  - Kibana:      http://localhost:5601"
    Write-Host "  - SkyWalking:  http://localhost:8080"
}

function Stop-Services {
    Write-Host ">>> 停止所有服务..." -ForegroundColor Yellow
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring down
    Write-Host "✅ 服务已停止" -ForegroundColor Green
}

function Restart-Services {
    Write-Host ">>> 重启所有服务..." -ForegroundColor Yellow
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME restart
    Write-Host "✅ 服务已重启" -ForegroundColor Green
}

function Show-Status {
    Write-Host ">>> 服务状态:" -ForegroundColor Cyan
    docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME ps
}

function Show-Logs {
    param([string[]]$Services)
    
    if ($Services.Count -eq 0) {
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME logs -f --tail=100
    } else {
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME logs -f --tail=100 $Services
    }
}

function Clean-All {
    Write-Host ">>> 警告: 这将删除所有容器和数据卷!" -ForegroundColor Red
    $confirm = Read-Host "确认继续? (y/N)"
    if ($confirm -eq "y" -or $confirm -eq "Y") {
        docker-compose -f $COMPOSE_FILE -p $PROJECT_NAME --profile monitoring down -v
        Write-Host "✅ 清理完成" -ForegroundColor Green
    } else {
        Write-Host "已取消"
    }
}

# 主程序
Show-Banner

switch ($Command.ToLower()) {
    "start" {
        Start-Services
    }
    "start-all" {
        Start-AllServices
    }
    "stop" {
        Stop-Services
    }
    "restart" {
        Restart-Services
    }
    "status" {
        Show-Status
    }
    "logs" {
        Show-Logs -Services $Args
    }
    "clean" {
        Clean-All
    }
    default {
        Show-Help
    }
}
