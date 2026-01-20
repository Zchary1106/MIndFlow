package com.enterprise.common.security.aspect;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.JakartaServletUtil;
import cn.hutool.json.JSONUtil;
import com.enterprise.common.security.annotation.AuditLog;
import com.enterprise.common.security.domain.AuditLogRecord;
import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Audit Log Aspect
 * Intercepts methods annotated with @AuditLog and records operation logs
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Aspect
@Order(20) // Run after permission check
@Component
@RequiredArgsConstructor
public class AuditLogAspect implements BeanFactoryAware {

    private BeanFactory beanFactory;
    
    private final ExpressionParser parser = new SpelExpressionParser();
    private final DefaultParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    
    // Audit log storage service - to be injected from concrete implementation
    private AuditLogStorage auditLogStorage;

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
        // Try to get the storage bean if available
        try {
            this.auditLogStorage = beanFactory.getBean(AuditLogStorage.class);
        } catch (BeansException e) {
            log.warn("AuditLogStorage bean not found, using default console logging");
        }
    }

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long startTime = System.currentTimeMillis();
        AuditLogRecord record = createAuditLogRecord(joinPoint, auditLog);
        
        Object result = null;
        Throwable error = null;
        
        try {
            result = joinPoint.proceed();
            record.setStatus(AuditLogRecord.STATUS_SUCCESS);
            
            // Save response if configured
            if (auditLog.saveResult() && result != null) {
                record.setResponseResult(truncateString(JSONUtil.toJsonStr(result), 2000));
            }
            
            return result;
        } catch (Throwable e) {
            error = e;
            record.setStatus(AuditLogRecord.STATUS_FAILURE);
            record.setErrorMessage(truncateString(e.getMessage(), 500));
            throw e;
        } finally {
            record.setExecutionTime(System.currentTimeMillis() - startTime);
            
            // Parse description with SpEL if needed
            if (StrUtil.isNotBlank(auditLog.description())) {
                String description = parseSpEL(auditLog.description(), joinPoint, result, error);
                record.setDescription(description);
            }
            
            // Save audit log asynchronously
            saveAuditLog(record);
        }
    }

    /**
     * Create audit log record from join point
     */
    private AuditLogRecord createAuditLogRecord(JoinPoint joinPoint, AuditLog auditLog) {
        AuditLogRecord record = new AuditLogRecord();
        record.setOperationTime(LocalDateTime.now());
        record.setCreatedAt(LocalDateTime.now());
        
        // Generate trace ID
        record.setTraceId(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        
        // Get current user
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser != null) {
            record.setUserId(loginUser.getUserId());
            record.setUsername(loginUser.getUsername());
        }
        
        // Set module and operation
        record.setModule(auditLog.module());
        record.setOperation(auditLog.operation());
        record.setBusinessType(auditLog.businessType().name());
        
        // Get target method
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        record.setTargetMethod(method.getDeclaringClass().getName() + "." + method.getName());
        
        // Get request info
        HttpServletRequest request = getRequest();
        if (request != null) {
            record.setRequestUrl(request.getRequestURI());
            record.setRequestMethod(request.getMethod());
            record.setClientIp(JakartaServletUtil.getClientIP(request));
            record.setUserAgent(truncateString(request.getHeader("User-Agent"), 500));
        }
        
        // Get request parameters
        if (auditLog.saveParams()) {
            String params = getRequestParams(joinPoint, auditLog.excludeParams());
            record.setRequestParams(truncateString(params, 2000));
        }
        
        return record;
    }

    /**
     * Get request parameters as JSON string
     */
    private String getRequestParams(JoinPoint joinPoint, String[] excludeParams) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            String[] parameterNames = signature.getParameterNames();
            Object[] args = joinPoint.getArgs();
            
            if (parameterNames == null || args == null) {
                return null;
            }
            
            Map<String, Object> params = new LinkedHashMap<>();
            Set<String> excludeSet = new HashSet<>(Arrays.asList(excludeParams));
            
            for (int i = 0; i < parameterNames.length; i++) {
                String paramName = parameterNames[i];
                Object paramValue = args[i];
                
                // Skip excluded parameters
                if (excludeSet.contains(paramName.toLowerCase())) {
                    params.put(paramName, "***");
                    continue;
                }
                
                // Skip non-serializable objects
                if (paramValue != null && !isSerializable(paramValue)) {
                    params.put(paramName, paramValue.getClass().getSimpleName());
                    continue;
                }
                
                params.put(paramName, paramValue);
            }
            
            return JSONUtil.toJsonStr(params);
        } catch (Exception e) {
            log.warn("Failed to get request params: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Parse SpEL expression in description
     */
    private String parseSpEL(String expression, JoinPoint joinPoint, Object result, Throwable error) {
        if (!expression.contains("#")) {
            return expression;
        }
        
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
            Object[] args = joinPoint.getArgs();
            
            StandardEvaluationContext context = new StandardEvaluationContext();
            if (beanFactory != null) {
                context.setBeanResolver(new BeanFactoryResolver(beanFactory));
            }
            
            // Add parameters to context
            if (parameterNames != null) {
                for (int i = 0; i < parameterNames.length; i++) {
                    context.setVariable(parameterNames[i], args[i]);
                }
            }
            
            // Add result and error
            context.setVariable("result", result);
            context.setVariable("error", error);
            
            return parser.parseExpression(expression).getValue(context, String.class);
        } catch (Exception e) {
            log.warn("Failed to parse SpEL expression: {}", e.getMessage());
            return expression;
        }
    }

    /**
     * Save audit log asynchronously
     */
    private void saveAuditLog(AuditLogRecord record) {
        try {
            if (auditLogStorage != null) {
                auditLogStorage.save(record);
            } else {
                // Default: log to console
                log.info("AUDIT: [{}] {} - {} {} {} - {}ms - {}", 
                        record.getTraceId(),
                        record.getUsername(),
                        record.getModule(),
                        record.getOperation(),
                        record.getStatus(),
                        record.getExecutionTime(),
                        record.getDescription());
            }
        } catch (Exception e) {
            log.error("Failed to save audit log: {}", e.getMessage(), e);
        }
    }

    /**
     * Get current HTTP request
     */
    private HttpServletRequest getRequest() {
        try {
            ServletRequestAttributes attributes = 
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Check if object is serializable to JSON
     */
    private boolean isSerializable(Object obj) {
        if (obj == null) return true;
        Class<?> clazz = obj.getClass();
        return !clazz.getName().startsWith("org.springframework") 
                && !clazz.getName().contains("Servlet")
                && !clazz.getName().contains("Request")
                && !clazz.getName().contains("Response")
                && !clazz.getName().contains("InputStream")
                && !clazz.getName().contains("OutputStream");
    }

    /**
     * Truncate string to max length
     */
    private String truncateString(String str, int maxLength) {
        if (str == null) return null;
        return str.length() > maxLength ? str.substring(0, maxLength) + "..." : str;
    }

    /**
     * Interface for audit log storage
     * Implement this in your service module
     */
    public interface AuditLogStorage {
        void save(AuditLogRecord record);
    }
}
