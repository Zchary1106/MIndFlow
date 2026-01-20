package com.enterprise.common.security.annotation;

import java.lang.annotation.*;

/**
 * Audit Log Annotation
 * Used to mark methods that require audit logging
 * 
 * @author Enterprise AI Team
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {
    
    /**
     * Module name
     * e.g., "Document", "User", "Task"
     */
    String module() default "";
    
    /**
     * Operation type
     * e.g., "Upload", "Delete", "Query", "Login"
     */
    String operation() default "";
    
    /**
     * Operation description (supports SpEL expressions)
     * e.g., "上传文档 #{#dto.title}", "删除用户 #{#userId}"
     */
    String description() default "";
    
    /**
     * Business type
     */
    BusinessType businessType() default BusinessType.OTHER;
    
    /**
     * Whether to save request parameters
     */
    boolean saveParams() default true;
    
    /**
     * Whether to save response data
     */
    boolean saveResult() default false;
    
    /**
     * Parameters to exclude from logging (sensitive data)
     */
    String[] excludeParams() default {"password", "token", "secret", "apiKey"};
    
    /**
     * Business type enumeration
     */
    enum BusinessType {
        /**
         * Query operation
         */
        QUERY,
        
        /**
         * Create operation
         */
        CREATE,
        
        /**
         * Update operation
         */
        UPDATE,
        
        /**
         * Delete operation
         */
        DELETE,
        
        /**
         * Export operation
         */
        EXPORT,
        
        /**
         * Import operation
         */
        IMPORT,
        
        /**
         * Login operation
         */
        LOGIN,
        
        /**
         * Logout operation
         */
        LOGOUT,
        
        /**
         * Other operation
         */
        OTHER
    }
}
