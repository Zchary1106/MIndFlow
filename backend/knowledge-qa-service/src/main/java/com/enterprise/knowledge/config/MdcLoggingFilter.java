package com.enterprise.knowledge.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * MDC 日志追踪过滤器
 * 为每个请求添加 traceId、userId 等信息，便于日志追踪
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@Order(1)
public class MdcLoggingFilter implements Filter {

    private static final String TRACE_ID = "traceId";
    private static final String USER_ID = "userId";
    private static final String REQUEST_ID = "requestId";
    private static final String REQUEST_URI = "requestUri";
    private static final String REQUEST_METHOD = "requestMethod";
    private static final String CLIENT_IP = "clientIp";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        
        try {
            // 设置 traceId（从请求头获取或生成新的）
            String traceId = httpRequest.getHeader("X-Trace-Id");
            if (traceId == null || traceId.isEmpty()) {
                traceId = generateTraceId();
            }
            MDC.put(TRACE_ID, traceId);
            
            // 设置 userId（从请求头获取，由 Gateway 设置）
            String userId = httpRequest.getHeader("X-User-Id");
            if (userId != null && !userId.isEmpty()) {
                MDC.put(USER_ID, userId);
            }
            
            // 设置 requestId
            String requestId = httpRequest.getHeader("X-Request-Id");
            if (requestId == null || requestId.isEmpty()) {
                requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
            }
            MDC.put(REQUEST_ID, requestId);
            
            // 设置请求相关信息
            MDC.put(REQUEST_URI, httpRequest.getRequestURI());
            MDC.put(REQUEST_METHOD, httpRequest.getMethod());
            MDC.put(CLIENT_IP, getClientIp(httpRequest));
            
            // 记录请求开始
            long startTime = System.currentTimeMillis();
            log.info("Request started: {} {}", httpRequest.getMethod(), httpRequest.getRequestURI());
            
            // 继续处理请求
            chain.doFilter(request, response);
            
            // 记录请求完成
            long duration = System.currentTimeMillis() - startTime;
            log.info("Request completed: {} {} - {}ms", 
                httpRequest.getMethod(), httpRequest.getRequestURI(), duration);
                
        } finally {
            // 清理 MDC
            MDC.clear();
        }
    }

    /**
     * 生成 traceId
     */
    private String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 获取客户端真实 IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理时，取第一个 IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
