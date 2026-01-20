# Knowledge QA Service Dockerfile
# Multi-stage build for optimized image size

# ============================================
# Stage 1: Build Stage
# ============================================
FROM maven:3.9-eclipse-temurin-17-alpine AS builder

WORKDIR /app

# Copy parent pom first for dependency caching
COPY pom.xml ./pom.xml
COPY common ./common

# Copy service pom and download dependencies (cached layer)
COPY knowledge-qa-service/pom.xml ./knowledge-qa-service/pom.xml
RUN mvn dependency:go-offline -pl knowledge-qa-service -am -B

# Copy source code
COPY knowledge-qa-service/src ./knowledge-qa-service/src

# Build the application
RUN mvn clean package -pl knowledge-qa-service -am -DskipTests -B

# ============================================
# Stage 2: Runtime Stage
# ============================================
FROM eclipse-temurin:17-jre-alpine

# Labels for image metadata
LABEL maintainer="MindFlow Team"
LABEL description="Knowledge QA Service - Document and Q&A Management"
LABEL version="1.0.0"

# Create non-root user for security
RUN addgroup -g 1000 appgroup && \
    adduser -u 1000 -G appgroup -D -s /bin/sh appuser

WORKDIR /app

# Install necessary packages
RUN apk add --no-cache \
    curl \
    tzdata \
    && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone \
    && apk del tzdata

# Copy the built jar from builder stage
COPY --from=builder /app/knowledge-qa-service/target/*.jar app.jar

# Create directories for logs and temp files
RUN mkdir -p /app/logs /app/temp && \
    chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose service port
EXPOSE 8082

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8082/actuator/health || exit 1

# JVM options for container environment
ENV JAVA_OPTS="-Xms256m -Xmx512m \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=100 \
    -XX:+UseStringDeduplication \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/app/logs/heapdump.hprof \
    -Djava.security.egd=file:/dev/./urandom \
    -Dfile.encoding=UTF-8 \
    -Duser.timezone=Asia/Shanghai"

# Spring profiles
ENV SPRING_PROFILES_ACTIVE=prod

# Application startup
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
