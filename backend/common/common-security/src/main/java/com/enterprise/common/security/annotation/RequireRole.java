package com.enterprise.common.security.annotation;

import java.lang.annotation.*;

/**
 * Role Annotation
 * Used to mark methods or classes that require specific roles
 * 
 * @author Enterprise AI Team
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    
    /**
     * Required role codes
     * User must have at least one of these roles
     */
    String[] value() default {};
    
    /**
     * Logic for multiple roles
     * AND = user must have ALL roles
     * OR = user must have ANY role (default)
     */
    RequirePermission.Logical logical() default RequirePermission.Logical.OR;
    
    /**
     * Description for documentation
     */
    String description() default "";
}
