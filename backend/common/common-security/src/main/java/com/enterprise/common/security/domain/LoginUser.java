package com.enterprise.common.security.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

/**
 * Login User - represents authenticated user info
 * 
 * @author Enterprise AI Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * User ID
     */
    private Long userId;

    /**
     * Username
     */
    private String username;

    /**
     * Nickname
     */
    private String nickname;

    /**
     * Email
     */
    private String email;

    /**
     * Avatar URL
     */
    private String avatar;

    /**
     * JWT Token
     */
    private String token;

    /**
     * Token expiration time (milliseconds)
     */
    private Long expireTime;

    /**
     * User roles
     */
    private Set<String> roles;

    /**
     * User permissions
     */
    private Set<String> permissions;

    /**
     * Check if user has specific role
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    /**
     * Check if user has specific permission
     */
    public boolean hasPermission(String permission) {
        if (permissions == null) {
            return false;
        }
        // Check for wildcard permission
        if (permissions.contains("*") || permissions.contains("*:*:*")) {
            return true;
        }
        return permissions.contains(permission);
    }

    /**
     * Check if user is admin
     */
    public boolean isAdmin() {
        return hasRole("ADMIN") || hasRole("admin");
    }
}
