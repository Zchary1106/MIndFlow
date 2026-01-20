#!/bin/bash

# MindFlow - Environment Setup Script
# This script helps set up the development environment

set -e  # Exit on error

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Functions
print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_info() {
    echo -e "${NC}ℹ $1${NC}"
}

check_command() {
    if command -v $1 &> /dev/null; then
        print_success "$1 is installed"
        return 0
    else
        print_error "$1 is not installed"
        return 1
    fi
}

# Banner
echo "=========================================="
echo "  MindFlow Setup"
echo "=========================================="
echo ""

# Step 1: Check Prerequisites
print_info "Step 1: Checking prerequisites..."
echo ""

ALL_GOOD=true

# Check Java
if check_command java; then
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -ge "17" ]; then
        print_success "Java version $JAVA_VERSION (OK)"
    else
        print_error "Java 17+ required, found version $JAVA_VERSION"
        ALL_GOOD=false
    fi
else
    ALL_GOOD=false
fi

# Check Maven
if check_command mvn; then
    MVN_VERSION=$(mvn -version | head -n 1 | cut -d' ' -f3)
    print_success "Maven version $MVN_VERSION"
else
    ALL_GOOD=false
fi

# Check Python
if check_command python3; then
    PYTHON_VERSION=$(python3 --version | cut -d' ' -f2)
    print_success "Python version $PYTHON_VERSION"
else
    print_warning "Python 3 not found, checking python..."
    if check_command python; then
        PYTHON_VERSION=$(python --version | cut -d' ' -f2)
        print_success "Python version $PYTHON_VERSION"
    else
        ALL_GOOD=false
    fi
fi

# Check Node.js
if check_command node; then
    NODE_VERSION=$(node --version)
    print_success "Node.js version $NODE_VERSION"
else
    ALL_GOOD=false
fi

# Check npm
if check_command npm; then
    NPM_VERSION=$(npm --version)
    print_success "npm version $NPM_VERSION"
else
    ALL_GOOD=false
fi

# Check Docker
if check_command docker; then
    DOCKER_VERSION=$(docker --version | cut -d' ' -f3 | tr -d ',')
    print_success "Docker version $DOCKER_VERSION"
else
    ALL_GOOD=false
fi

# Check Docker Compose
if check_command docker-compose; then
    COMPOSE_VERSION=$(docker-compose --version | cut -d' ' -f4 | tr -d ',')
    print_success "Docker Compose version $COMPOSE_VERSION"
else
    print_warning "docker-compose not found as separate command"
    if docker compose version &> /dev/null; then
        print_success "Docker Compose (plugin) is available"
    else
        ALL_GOOD=false
    fi
fi

echo ""

if [ "$ALL_GOOD" = false ]; then
    print_error "Some prerequisites are missing. Please install them before continuing."
    echo ""
    print_info "Installation guides:"
    print_info "  Java 17: https://adoptium.net/"
    print_info "  Maven: https://maven.apache.org/install.html"
    print_info "  Python 3.10+: https://www.python.org/downloads/"
    print_info "  Node.js 18+: https://nodejs.org/"
    print_info "  Docker: https://docs.docker.com/get-docker/"
    exit 1
fi

print_success "All prerequisites are installed!"
echo ""

# Step 2: Create .env file
print_info "Step 2: Setting up environment variables..."
echo ""

ENV_FILE="infrastructure/docker/.env"

if [ -f "$ENV_FILE" ]; then
    print_warning ".env file already exists"
    read -p "Do you want to overwrite it? (y/n) " -n 1 -r
    echo ""
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        print_info "Skipping .env file creation"
    else
        rm "$ENV_FILE"
    fi
fi

if [ ! -f "$ENV_FILE" ]; then
    print_info "Creating .env file..."
    read -p "Enter your Anthropic API key (or press Enter to skip): " ANTHROPIC_KEY
    read -p "Enter your OpenAI API key (or press Enter to skip): " OPENAI_KEY

    cat > "$ENV_FILE" << EOF
# AI Service API Keys
# Get your keys from:
# - Anthropic: https://console.anthropic.com/
# - OpenAI: https://platform.openai.com/

ANTHROPIC_API_KEY=${ANTHROPIC_KEY:-your_anthropic_api_key_here}
OPENAI_API_KEY=${OPENAI_KEY:-your_openai_api_key_here}

# Database Configuration
MYSQL_ROOT_PASSWORD=root123
MYSQL_DATABASE=mindflow

# Redis Configuration
REDIS_PASSWORD=redis123

# RabbitMQ Configuration
RABBITMQ_DEFAULT_USER=admin
RABBITMQ_DEFAULT_PASS=admin123

# MinIO Configuration
MINIO_ROOT_USER=minioadmin
MINIO_ROOT_PASSWORD=minioadmin123

# Nacos Configuration
NACOS_USERNAME=nacos
NACOS_PASSWORD=nacos
EOF

    print_success ".env file created at $ENV_FILE"
fi

echo ""

# Step 3: Start Infrastructure
print_info "Step 3: Starting infrastructure services..."
echo ""

read -p "Do you want to start infrastructure services now? (y/n) " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
    print_info "Starting Docker services (this may take a few minutes)..."
    cd infrastructure/docker

    # Start critical services first
    print_info "Starting MySQL..."
    docker-compose up -d mysql
    sleep 10

    print_info "Starting Redis, RabbitMQ, MinIO..."
    docker-compose up -d redis rabbitmq minio etcd
    sleep 5

    print_info "Starting Milvus..."
    docker-compose up -d milvus
    sleep 5

    print_info "Starting Nacos..."
    docker-compose up -d nacos
    sleep 10

    print_info "Starting Skywalking..."
    docker-compose up -d skywalking-oap skywalking-ui
    sleep 5

    cd ../..

    print_success "Infrastructure services started!"
    echo ""

    print_info "Checking service health..."
    cd infrastructure/docker
    docker-compose ps
    cd ../..
    echo ""

    print_info "Service URLs:"
    print_info "  Nacos Console: http://localhost:8848/nacos (nacos/nacos)"
    print_info "  MinIO Console: http://localhost:9001 (minioadmin/minioadmin123)"
    print_info "  RabbitMQ Management: http://localhost:15672 (admin/admin123)"
    print_info "  Skywalking UI: http://localhost:8080"
else
    print_info "Skipping infrastructure startup"
fi

echo ""

# Step 4: Install Python Dependencies
print_info "Step 4: Installing Python dependencies for AI services..."
echo ""

read -p "Do you want to install Python dependencies now? (y/n) " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
    # Embedding Service
    print_info "Installing embedding service dependencies..."
    cd ai-services/embedding-service
    if command -v python3 &> /dev/null; then
        python3 -m pip install -r requirements.txt
    else
        python -m pip install -r requirements.txt
    fi
    cd ../..
    print_success "Embedding service dependencies installed"

    # LLM Service
    print_info "Installing LLM service dependencies..."
    cd ai-services/llm-service
    if command -v python3 &> /dev/null; then
        python3 -m pip install -r requirements.txt
    else
        python -m pip install -r requirements.txt
    fi
    cd ../..
    print_success "LLM service dependencies installed"
else
    print_info "Skipping Python dependencies installation"
fi

echo ""

# Step 5: Build Backend
print_info "Step 5: Building backend services..."
echo ""

read -p "Do you want to build backend services now? (y/n) " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
    print_info "Building with Maven (this may take a few minutes)..."
    cd backend
    mvn clean install -DskipTests
    cd ..
    print_success "Backend services built successfully!"
else
    print_info "Skipping backend build"
fi

echo ""

# Step 6: Install Frontend Dependencies
print_info "Step 6: Installing frontend dependencies..."
echo ""

read -p "Do you want to install frontend dependencies now? (y/n) " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
    print_info "Installing npm packages..."
    cd frontend/admin-portal
    npm install
    cd ../..
    print_success "Frontend dependencies installed!"
else
    print_info "Skipping frontend dependencies installation"
fi

echo ""

# Summary
echo "=========================================="
echo "  Setup Complete!"
echo "=========================================="
echo ""

print_success "Environment setup is complete!"
echo ""

print_info "Next steps:"
echo ""
echo "1. Start AI Services (in separate terminals):"
echo "   Terminal 1: cd ai-services/embedding-service && python main.py"
echo "   Terminal 2: cd ai-services/llm-service && python main.py"
echo ""
echo "2. Start Backend Services (in separate terminals):"
echo "   Terminal 3: cd backend/gateway-service && mvn spring-boot:run"
echo "   Terminal 4: cd backend/knowledge-qa-service && mvn spring-boot:run"
echo "   Terminal 5: cd backend/task-scheduler-service && mvn spring-boot:run"
echo ""
echo "3. Start Frontend:"
echo "   Terminal 6: cd frontend/admin-portal && npm run dev"
echo ""

print_info "For detailed instructions, see:"
echo "  - QUICKSTART.md - Quick start guide"
echo "  - README.md - Full documentation"
echo "  - PROJECT_SUMMARY.md - Project overview"
echo ""

print_info "Default credentials:"
echo "  - Admin user: admin / admin123"
echo "  - Nacos: nacos / nacos"
echo "  - RabbitMQ: admin / admin123"
echo "  - MinIO: minioadmin / minioadmin123"
echo ""

print_success "Happy coding! 🚀"
