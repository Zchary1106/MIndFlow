package com.enterprise.common.security.annotation;

import java.lang.annotation.*;

/**
 * Permission Annotation
 * Used to mark methods or classes that require specific permissions
 * 
 * @author Enterprise AI Team
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    
    /**
     * Required permission codes
     * User must have at least one of these permissions
     */
    String[] value() default {};
    
    /**
     * Logic for multiple permissions
     * AND = user must have ALL permissions
     * OR = user must have ANY permission (default)
     */
    Logical logical() default Logical.OR;
    
    /**
     * Description for documentation
     */
    String description() default "";
    
    /**
     * Permission logic type
     */
    enum Logical {
        /**
         * User must have ALL specified permissions
         */
        AND,
        
        /**
         * User must have ANY of the specified permissions
         */
        OR
    }
}
