package com.enterprise.common.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Requires Authentication annotation
 * Marks a method or class as requiring authentication
 * Replaces Shiro's @RequiresAuthentication
 * 
 * @author Enterprise AI Team
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresAuthentication {
}
