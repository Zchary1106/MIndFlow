package com.enterprise.common.core.ratelimit;

import com.enterprise.common.core.exception.RateLimitException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

/**
 * Rate Limit Aspect - 限流切面
 * 
 * 通过 AOP 实现声明式限流，支持：
 * - 方法级别限流
 * - 类级别限流（应用到类的所有方法）
 * - SpEL 表达式自定义限流 key
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Aspect
@Component
@Order(1) // 高优先级，在其他切面之前执行
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RateLimitHandler rateLimitHandler;

    private final ExpressionParser expressionParser = new SpelExpressionParser();
    private final ParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();

    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    /**
     * 切入点：方法上有 @RateLimit 注解
     */
    @Pointcut("@annotation(com.enterprise.common.core.ratelimit.RateLimit)")
    public void rateLimitMethodPointcut() {}

    /**
     * 切入点：类上有 @RateLimit 注解
     */
    @Pointcut("@within(com.enterprise.common.core.ratelimit.RateLimit)")
    public void rateLimitClassPointcut() {}

    /**
     * 限流检查
     */
    @Before("rateLimitMethodPointcut() || rateLimitClassPointcut()")
    public void checkRateLimit(JoinPoint joinPoint) {
        if (!enabled) {
            return;
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        // 优先获取方法上的注解，其次获取类上的注解
        RateLimit rateLimit = method.getAnnotation(RateLimit.class);
        if (rateLimit == null) {
            rateLimit = method.getDeclaringClass().getAnnotation(RateLimit.class);
        }

        if (rateLimit == null) {
            return;
        }

        // 构建限流 key
        String limitKey = buildLimitKey(rateLimit, method, joinPoint.getArgs());

        // 执行限流检查
        RateLimitHandler.RateLimitResult result = rateLimitHandler.checkLimit(
                limitKey,
                rateLimit.limit(),
                rateLimit.window(),
                rateLimit.timeUnit()
        );

        if (!result.allowed()) {
            log.warn("Rate limit exceeded: key={}, limit={}, current={}", 
                    limitKey, rateLimit.limit(), result.currentCount());
            
            throw new RateLimitException(
                    rateLimit.message(),
                    limitKey,
                    rateLimit.limit(),
                    result.currentCount(),
                    result.waitTimeSeconds()
            );
        }

        log.debug("Rate limit check passed: key={}, current={}/{}", 
                limitKey, result.currentCount(), rateLimit.limit());
    }

    /**
     * 构建限流 key
     */
    private String buildLimitKey(RateLimit rateLimit, Method method, Object[] args) {
        StringBuilder keyBuilder = new StringBuilder();

        // 基础 key：方法全限定名或自定义 key
        String baseKey = rateLimit.key();
        if (baseKey.isEmpty()) {
            baseKey = method.getDeclaringClass().getName() + "." + method.getName();
        } else if (baseKey.contains("#")) {
            // 解析 SpEL 表达式
            baseKey = parseSpelExpression(baseKey, method, args);
        }
        keyBuilder.append(baseKey);

        // 根据限流类型添加后缀
        switch (rateLimit.type()) {
            case IP -> {
                String ip = getClientIp();
                keyBuilder.append(":ip:").append(ip);
            }
            case USER -> {
                String userId = getCurrentUserId();
                keyBuilder.append(":user:").append(userId);
            }
            case IP_USER -> {
                String ip = getClientIp();
                String userId = getCurrentUserId();
                keyBuilder.append(":ip:").append(ip).append(":user:").append(userId);
            }
            case CUSTOM -> {
                // 完全使用自定义 key，不添加后缀
            }
            default -> {
                // DEFAULT: 不添加后缀，全局限流
            }
        }

        return keyBuilder.toString();
    }

    /**
     * 解析 SpEL 表达式
     */
    private String parseSpelExpression(String expression, Method method, Object[] args) {
        try {
            EvaluationContext context = new MethodBasedEvaluationContext(
                    null, method, args, parameterNameDiscoverer
            );
            
            // 添加 request 变量
            HttpServletRequest request = getHttpServletRequest();
            if (request != null) {
                context.setVariable("request", request);
            }

            Object value = expressionParser.parseExpression(expression).getValue(context);
            return value != null ? value.toString() : "null";
        } catch (Exception e) {
            log.warn("Failed to parse SpEL expression: {}", expression, e);
            return expression;
        }
    }

    /**
     * 获取客户端 IP
     */
    private String getClientIp() {
        HttpServletRequest request = getHttpServletRequest();
        if (request == null) {
            return "unknown";
        }

        // 尝试从代理头获取真实 IP
        String[] headers = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_CLIENT_IP",
                "HTTP_X_FORWARDED_FOR"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For 可能包含多个 IP，取第一个
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        return request.getRemoteAddr();
    }

    /**
     * 获取当前用户 ID
     */
    private String getCurrentUserId() {
        // 从 SecurityContext 或 Request Attribute 获取用户 ID
        HttpServletRequest request = getHttpServletRequest();
        if (request != null) {
            Object userId = request.getAttribute("userId");
            if (userId != null) {
                return userId.toString();
            }
        }
        return "anonymous";
    }

    /**
     * 获取 HttpServletRequest
     */
    private HttpServletRequest getHttpServletRequest() {
        ServletRequestAttributes attributes = 
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }
}
