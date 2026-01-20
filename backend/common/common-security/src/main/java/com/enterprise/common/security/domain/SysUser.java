package com.enterprise.common.security.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * User entity for authentication
 * 
 * @author Enterprise AI Team
 */
@Data
@TableName("user")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * Username
     */
    private String username;

    /**
     * Password (encrypted)
     */
    private String password;

    /**
     * Nickname
     */
    private String nickname;

    /**
     * Email
     */
    private String email;

    /**
     * Phone number
     */
    private String phone;

    /**
     * Avatar URL
     */
    private String avatar;

    /**
     * OAuth2 provider (e.g., google, github)
     */
    private String oauth2Provider;

    /**
     * OAuth2 provider user id
     */
    private String oauth2Id;

    /**
     * Status (0: disabled, 1: enabled)
     */
    private Integer status;

    /**
     * User role (USER, ADMIN, MANAGER)
     */
    private String role;

    /**
     * Last login time
     */
    private LocalDateTime lastLoginTime;

    /**
     * Last login IP
     */
    private String lastLoginIp;

    /**
     * Create time
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * Update time
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * Logical delete flag
     */
    @TableLogic
    private Integer deleted;

    /**
     * User roles (not stored in database, loaded from association)
     */
    @TableField(exist = false)
    private Set<String> roles;

    /**
     * User permissions (not stored in database, loaded from association)
     */
    @TableField(exist = false)
    private Set<String> permissions;

    /**
     * Check if user is enabled
     */
    public boolean isEnabled() {
        return status != null && status == 1;
    }
}
