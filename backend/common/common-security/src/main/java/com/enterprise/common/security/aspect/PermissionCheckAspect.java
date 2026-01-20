package com.enterprise.common.security.aspect;

import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.common.security.annotation.RequirePermission;
import com.enterprise.common.security.annotation.RequireRole;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.utils.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

/**
 * Permission Check Aspect
 * Intercepts methods annotated with @RequirePermission, @RequireRole or @RequiresAuthentication
 * and validates that the current user has the required permissions/roles
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Aspect
@Order(10) // Run before other aspects like audit logging
@Component
public class PermissionCheckAspect {

    // ==================== Pointcut Definitions ====================
    
    /**
     * 切入点：所有带 @RequirePermission 注解的方法
     */
    @Pointcut("@annotation(com.enterprise.common.security.annotation.RequirePermission)")
    public void requirePermissionPointcut() {}
    
    /**
     * 切入点：所有带 @RequireRole 注解的方法
     */
    @Pointcut("@annotation(com.enterprise.common.security.annotation.RequireRole)")
    public void requireRolePointcut() {}
    
    /**
     * 切入点：所有带 @RequiresAuthentication 注解的方法
     */
    @Pointcut("@annotation(com.enterprise.common.security.annotation.RequiresAuthentication)")
    public void requiresAuthenticationPointcut() {}
    
    /**
     * 切入点：Controller 层所有公开方法
     */
    @Pointcut("execution(public * com.enterprise..controller..*.*(..))")
    public void controllerPointcut() {}
    
    /**
     * 切入点：Service 层所有公开方法
     */
    @Pointcut("execution(public * com.enterprise..service..*.*(..))")
    public void servicePointcut() {}

    // ==================== Advice Definitions ====================

    /**
     * Check authentication before method execution
     * Validates that user is authenticated
     */
    @Before("requiresAuthenticationPointcut()")
    public void checkAuthentication(JoinPoint joinPoint) {
        if (!SecurityUtils.isAuthenticated()) {
            log.warn("Unauthenticated access attempt to {}", getMethodName(joinPoint));
            throw new BusinessException(401, "请先登录");
        }
        log.debug("Authentication check passed for method {}", getMethodName(joinPoint));
    }

    /**
     * Check permission before method execution
     * 使用内联绑定方式获取注解参数，简化代码
     */
    @Before("requirePermissionPointcut() && @annotation(requirePermission)")
    public void checkPermission(JoinPoint joinPoint, RequirePermission requirePermission) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        
        if (loginUser == null) {
            throw new BusinessException(401, "请先登录");
        }
        
        // Admin bypasses all permission checks
        if (loginUser.isAdmin()) {
            log.debug("Admin user bypasses permission check: {}", loginUser.getUsername());
            return;
        }
        
        String[] requiredPermissions = requirePermission.value();
        
        if (requiredPermissions.length == 0) {
            return; // No specific permission required
        }
        
        RequirePermission.Logical logical = requirePermission.logical();
        Set<String> userPermissions = loginUser.getPermissions();
        
        if (userPermissions == null || userPermissions.isEmpty()) {
            logAccessDenied(joinPoint, requiredPermissions);
            throw new BusinessException(403, "权限不足，请联系管理员");
        }
        
        boolean hasPermission;
        
        if (logical == RequirePermission.Logical.AND) {
            // Must have ALL permissions
            hasPermission = Arrays.stream(requiredPermissions)
                    .allMatch(perm -> hasPermission(userPermissions, perm));
        } else {
            // Must have ANY permission
            hasPermission = Arrays.stream(requiredPermissions)
                    .anyMatch(perm -> hasPermission(userPermissions, perm));
        }
        
        if (!hasPermission) {
            logAccessDenied(joinPoint, requiredPermissions);
            throw new BusinessException(403, "权限不足: 需要 " + Arrays.toString(requiredPermissions));
        }
        
        log.debug("Permission check passed for user {} on method {}", 
                loginUser.getUsername(), getMethodName(joinPoint));
    }

    /**
     * Check role before method execution
     * 使用内联绑定方式获取注解参数
     */
    @Before("requireRolePointcut() && @annotation(requireRole)")
    public void checkRole(JoinPoint joinPoint, RequireRole requireRole) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        
        if (loginUser == null) {
            throw new BusinessException(401, "请先登录");
        }
        
        // Admin bypasses all role checks
        if (loginUser.isAdmin()) {
            log.debug("Admin user bypasses role check: {}", loginUser.getUsername());
            return;
        }
        
        String[] requiredRoles = requireRole.value();
        
        if (requiredRoles.length == 0) {
            return; // No specific role required
        }
        
        RequirePermission.Logical logical = requireRole.logical();
        Set<String> userRoles = loginUser.getRoles();
        
        if (userRoles == null || userRoles.isEmpty()) {
            logAccessDenied(joinPoint, requiredRoles);
            throw new BusinessException(403, "角色权限不足，请联系管理员");
        }
        
        boolean hasRole;
        
        if (logical == RequirePermission.Logical.AND) {
            // Must have ALL roles
            hasRole = userRoles.containsAll(Arrays.asList(requiredRoles));
        } else {
            // Must have ANY role
            hasRole = Arrays.stream(requiredRoles)
                    .anyMatch(userRoles::contains);
        }
        
        if (!hasRole) {
            logAccessDenied(joinPoint, requiredRoles);
            throw new BusinessException(403, "角色权限不足: 需要 " + Arrays.toString(requiredRoles));
        }
        
        log.debug("Role check passed for user {} on method {}", 
                loginUser.getUsername(), getMethodName(joinPoint));
    }

    /**
     * Check if user has specific permission (with wildcard support)
     */
    private boolean hasPermission(Set<String> userPermissions, String requiredPermission) {
        // Direct match
        if (userPermissions.contains(requiredPermission)) {
            return true;
        }
        
        // Wildcard match: user has "document:*" and required is "document:upload"
        String[] parts = requiredPermission.split(":");
        
        if (parts.length >= 2) {
            // Check module wildcard: "document:*"
            if (userPermissions.contains(parts[0] + ":*")) {
                return true;
            }
            
            // Check full wildcard: "*:*" or "*"
            if (userPermissions.contains("*:*") || userPermissions.contains("*")) {
                return true;
            }
            
            // Check two-level wildcard: "document:upload:*"
            if (parts.length >= 3 && userPermissions.contains(parts[0] + ":" + parts[1] + ":*")) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * Log access denied event
     */
    private void logAccessDenied(JoinPoint joinPoint, String[] required) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        String username = loginUser != null ? loginUser.getUsername() : "anonymous";
        String method = getMethodName(joinPoint);
        
        log.warn("Access denied for user {} on method {}: required {}", 
                username, method, Arrays.toString(required));
    }

    /**
     * Get method name from join point
     */
    private String getMethodName(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        return method.getDeclaringClass().getSimpleName() + "." + method.getName();
    }
}
