package com.enterprise.common.security.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Permission Entity
 * Represents a single permission in the system
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * Permission ID
     */
    private Long id;
    
    /**
     * Permission code (unique identifier)
     * Format: module:resource:action
     * Example: document:upload, qa:query, task:execute, system:user:manage
     */
    private String code;
    
    /**
     * Permission name for display
     */
    private String name;
    
    /**
     * Permission description
     */
    private String description;
    
    /**
     * Module this permission belongs to
     */
    private String module;
    
    /**
     * Permission type: MENU, BUTTON, API
     */
    private String type;
    
    /**
     * Parent permission ID (for tree structure)
     */
    private Long parentId;
    
    /**
     * Sort order
     */
    private Integer sortOrder;
    
    /**
     * Is this permission enabled
     */
    private Boolean enabled;
    
    /**
     * Creation time
     */
    private LocalDateTime createdAt;
    
    /**
     * Update time
     */
    private LocalDateTime updatedAt;
    
    // ============ Common Permission Codes ============
    
    // Document permissions
    public static final String DOC_VIEW = "document:view";
    public static final String DOC_UPLOAD = "document:upload";
    public static final String DOC_DELETE = "document:delete";
    public static final String DOC_MANAGE = "document:manage";
    
    // QA permissions
    public static final String QA_QUERY = "qa:query";
    public static final String QA_HISTORY = "qa:history";
    
    // Task permissions
    public static final String TASK_VIEW = "task:view";
    public static final String TASK_CREATE = "task:create";
    public static final String TASK_EXECUTE = "task:execute";
    public static final String TASK_MANAGE = "task:manage";
    
    // System permissions
    public static final String SYS_USER_VIEW = "system:user:view";
    public static final String SYS_USER_MANAGE = "system:user:manage";
    public static final String SYS_ROLE_MANAGE = "system:role:manage";
    public static final String SYS_CONFIG_MANAGE = "system:config:manage";
    public static final String SYS_LOG_VIEW = "system:log:view";
    
    // Admin permission (super admin)
    public static final String ADMIN = "admin";
}
