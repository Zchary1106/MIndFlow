package com.enterprise.knowledge.config;

import com.enterprise.common.security.utils.SecurityUtils;
import com.enterprise.knowledge.service.ApiStatsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * API 统计拦截器
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiStatsInterceptor implements HandlerInterceptor {

    private final ApiStatsService apiStatsService;

    private static final String START_TIME_ATTR = "api_stats_start_time";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, 
                                Object handler, Exception ex) {
        try {
            Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
            if (startTime == null) {
                return;
            }

            long responseTime = System.currentTimeMillis() - startTime;
            String endpoint = request.getRequestURI();
            String method = request.getMethod();
            int statusCode = response.getStatus();

            // 获取当前用户ID
            Long userId = null;
            try {
                userId = SecurityUtils.getCurrentUserId();
            } catch (Exception e) {
                // 未登录用户
            }

            // 记录统计
            apiStatsService.recordApiCall(endpoint, method, userId, responseTime, statusCode);

        } catch (Exception e) {
            log.error("Failed to record API stats in interceptor", e);
        }
    }
}
