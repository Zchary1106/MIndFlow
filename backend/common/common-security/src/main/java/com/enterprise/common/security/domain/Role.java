package com.enterprise.common.security.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Role Entity
 * Represents a role that can be assigned to users
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * Role ID
     */
    private Long id;
    
    /**
     * Role code (unique identifier)
     */
    private String code;
    
    /**
     * Role name for display
     */
    private String name;
    
    /**
     * Role description
     */
    private String description;
    
    /**
     * Sort order
     */
    private Integer sortOrder;
    
    /**
     * Is this role enabled
     */
    private Boolean enabled;
    
    /**
     * Is this a system built-in role
     */
    private Boolean builtIn;
    
    /**
     * Data scope:
     * ALL - all data
     * DEPT - department data
     * SELF - own data only
     */
    private String dataScope;
    
    /**
     * Permissions assigned to this role
     */
    private Set<String> permissions;
    
    /**
     * Creation time
     */
    private LocalDateTime createdAt;
    
    /**
     * Update time
     */
    private LocalDateTime updatedAt;
    
    // ============ Built-in Role Codes ============
    
    /**
     * Super administrator - has all permissions
     */
    public static final String ROLE_ADMIN = "ADMIN";
    
    /**
     * Manager - can manage documents and tasks
     */
    public static final String ROLE_MANAGER = "MANAGER";
    
    /**
     * Regular user - can query and view
     */
    public static final String ROLE_USER = "USER";
    
    /**
     * Guest - read only access
     */
    public static final String ROLE_GUEST = "GUEST";
    
    /**
     * Check if this is an admin role
     */
    public boolean isAdmin() {
        return ROLE_ADMIN.equals(this.code);
    }
}
