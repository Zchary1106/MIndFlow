package com.enterprise.common.database.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus Auto Fill Handler
 * Automatically fills createTime, updateTime, createBy, updateBy fields
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        log.debug("Auto filling insert fields");
        
        // Fill create time
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());
        
        // Fill update time
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
        
        // Fill creator (get from SecurityContext in real application)
        this.strictInsertFill(metaObject, "createBy", String.class, getCurrentUser());
        
        // Fill updater
        this.strictInsertFill(metaObject, "updateBy", String.class, getCurrentUser());
        
        // Fill deleted flag
        this.strictInsertFill(metaObject, "deleted", Integer.class, 0);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        log.debug("Auto filling update fields");
        
        // Fill update time
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
        
        // Fill updater
        this.strictUpdateFill(metaObject, "updateBy", String.class, getCurrentUser());
    }

    /**
     * Get current user from Spring Security context
     */
    protected String getCurrentUser() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated() 
                && !"anonymousUser".equals(authentication.getPrincipal())) {
                return authentication.getName();
            }
            return "system";
        } catch (Exception e) {
            // Security context not available
            return "system";
        }
    }
}
