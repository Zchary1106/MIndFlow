package com.enterprise.common.security.oauth2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * OAuth2 用户信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OAuth2UserInfo {
    
    /**
     * OAuth2 提供商的用户ID
     */
    private String providerId;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 用户名/昵称
     */
    private String name;
    
    /**
     * 头像 URL
     */
    private String avatar;
    
    /**
     * OAuth2 提供商 (google, microsoft)
     */
    private String provider;
}
