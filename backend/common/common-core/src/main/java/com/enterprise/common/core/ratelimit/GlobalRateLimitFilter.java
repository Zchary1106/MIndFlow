package com.enterprise.common.core.ratelimit;

import com.enterprise.common.core.exception.RateLimitException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Global Rate Limit Filter - 全局限流过滤器
 * 
 * 在所有请求进入时进行全局限流检查，作为第一道防线
 * 可以按 IP 或全局进行限流
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "rate-limit.global.enabled", havingValue = "true", matchIfMissing = false)
public class GlobalRateLimitFilter implements Filter {

    private final RateLimitHandler rateLimitHandler;

    /**
     * 全局限流开关
     */
    @Value("${rate-limit.global.enabled:false}")
    private boolean enabled;

    /**
     * 每个 IP 每秒最大请求数
     */
    @Value("${rate-limit.global.ip-limit:100}")
    private int ipLimit;

    /**
     * 全局每秒最大请求数
     */
    @Value("${rate-limit.global.total-limit:10000}")
    private int totalLimit;

    /**
     * 时间窗口（秒）
     */
    @Value("${rate-limit.global.window:1}")
    private int window;

    /**
     * 白名单 IP（逗号分隔）
     */
    @Value("${rate-limit.global.whitelist:127.0.0.1,0:0:0:0:0:0:0:1}")
    private String whitelist;

    /**
     * 排除的路径前缀（逗号分隔）
     */
    @Value("${rate-limit.global.exclude-paths:/actuator,/health,/favicon.ico}")
    private String excludePaths;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestUri = httpRequest.getRequestURI();
        String clientIp = getClientIp(httpRequest);

        // 检查是否在排除路径中
        if (isExcludedPath(requestUri)) {
            chain.doFilter(request, response);
            return;
        }

        // 检查是否在白名单中
        if (isWhitelisted(clientIp)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            // IP 级别限流
            checkIpLimit(clientIp);
            
            // 全局限流
            checkTotalLimit();

            chain.doFilter(request, response);
            
        } catch (RateLimitException e) {
            handleRateLimitExceeded(httpResponse, e);
        }
    }

    /**
     * 检查 IP 级别限流
     */
    private void checkIpLimit(String ip) {
        String key = "global:ip:" + ip;
        RateLimitHandler.RateLimitResult result = 
                rateLimitHandler.checkLimit(key, ipLimit, window, TimeUnit.SECONDS);
        
        if (!result.allowed()) {
            log.warn("IP rate limit exceeded: ip={}, limit={}/{}s", ip, ipLimit, window);
            throw new RateLimitException(
                    "IP request rate exceeded",
                    key,
                    ipLimit,
                    result.currentCount(),
                    result.waitTimeSeconds()
            );
        }
    }

    /**
     * 检查全局限流
     */
    private void checkTotalLimit() {
        String key = "global:total";
        RateLimitHandler.RateLimitResult result = 
                rateLimitHandler.checkLimit(key, totalLimit, window, TimeUnit.SECONDS);
        
        if (!result.allowed()) {
            log.warn("Global rate limit exceeded: limit={}/{}s", totalLimit, window);
            throw new RateLimitException(
                    "Server is busy, please try again later",
                    key,
                    totalLimit,
                    result.currentCount(),
                    result.waitTimeSeconds()
            );
        }
    }

    /**
     * 处理限流超限
     */
    private void handleRateLimitExceeded(HttpServletResponse response, RateLimitException e) 
            throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        
        // 设置 Retry-After 头
        if (e.getRetryAfterSeconds() > 0) {
            response.setHeader("Retry-After", String.valueOf(e.getRetryAfterSeconds()));
        }
        
        // 设置限流相关头
        response.setHeader("X-RateLimit-Limit", String.valueOf(e.getLimit()));
        response.setHeader("X-RateLimit-Remaining", "0");
        
        String errorJson = String.format(
                "{\"code\":429,\"message\":\"%s\",\"retryAfter\":%d}",
                e.getMessage(),
                e.getRetryAfterSeconds()
        );
        
        response.getWriter().write(errorJson);
    }

    /**
     * 检查路径是否在排除列表中
     */
    private boolean isExcludedPath(String uri) {
        if (excludePaths == null || excludePaths.isEmpty()) {
            return false;
        }
        for (String path : excludePaths.split(",")) {
            if (uri.startsWith(path.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查 IP 是否在白名单中
     */
    private boolean isWhitelisted(String ip) {
        if (whitelist == null || whitelist.isEmpty()) {
            return false;
        }
        for (String whiteIp : whitelist.split(",")) {
            if (whiteIp.trim().equals(ip)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取客户端 IP
     */
    private String getClientIp(HttpServletRequest request) {
        String[] headers = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        return request.getRemoteAddr();
    }

    @Override
    public void init(FilterConfig filterConfig) {
        log.info("Global rate limit filter initialized - IP limit: {}/{}s, Total limit: {}/{}s",
                ipLimit, window, totalLimit, window);
    }

    @Override
    public void destroy() {
        log.info("Global rate limit filter destroyed");
    }
}
