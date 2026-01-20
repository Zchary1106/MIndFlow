package com.enterprise.common.security.oauth2;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * OAuth2 用户服务
 * 处理第三方登录用户的创建和绑定
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2UserService {

    private final RedisTemplate<String, Object> redisTemplate;
    
    private static final String OAUTH2_USER_PREFIX = "oauth2:user:";

    /**
     * 处理 OAuth2 用户登录
     * 如果用户不存在则创建，存在则返回
     * 
     * @param provider OAuth2 提供商 (google, microsoft)
     * @param userInfo 用户信息
     * @return 用户ID
     */
    public Long processOAuth2User(String provider, OAuth2UserInfo userInfo) {
        String key = OAUTH2_USER_PREFIX + provider + ":" + userInfo.getProviderId();
        
        // 检查是否已存在
        Object existingUserId = redisTemplate.opsForValue().get(key);
        if (existingUserId != null) {
            log.info("OAuth2 用户已存在: provider={}, email={}", provider, userInfo.getEmail());
            return Long.parseLong(existingUserId.toString());
        }
        
        // 创建新用户 (这里简化处理，实际应该存入数据库)
        // TODO: 实际项目中应该调用 UserService 创建用户
        Long userId = generateUserId(userInfo);
        
        // 缓存 OAuth2 用户映射
        redisTemplate.opsForValue().set(key, userId, 365, TimeUnit.DAYS);
        
        // 缓存用户信息
        String userInfoKey = "user:info:" + userId;
        redisTemplate.opsForHash().put(userInfoKey, "email", userInfo.getEmail());
        redisTemplate.opsForHash().put(userInfoKey, "name", userInfo.getName());
        redisTemplate.opsForHash().put(userInfoKey, "avatar", userInfo.getAvatar() != null ? userInfo.getAvatar() : "");
        redisTemplate.opsForHash().put(userInfoKey, "provider", provider);
        redisTemplate.expire(userInfoKey, 365, TimeUnit.DAYS);
        
        log.info("创建 OAuth2 用户: provider={}, email={}, userId={}", provider, userInfo.getEmail(), userId);
        return userId;
    }

    /**
     * 生成用户ID (简化实现)
     * 实际项目中应该由数据库自增生成
     */
    private Long generateUserId(OAuth2UserInfo userInfo) {
        // 使用邮箱 hashCode 作为简化的用户ID
        return (long) Math.abs(userInfo.getEmail().hashCode());
    }

    /**
     * 根据 OAuth2 信息获取用户ID
     */
    public Long getUserIdByOAuth2(String provider, String providerId) {
        String key = OAUTH2_USER_PREFIX + provider + ":" + providerId;
        Object userId = redisTemplate.opsForValue().get(key);
        return userId != null ? Long.parseLong(userId.toString()) : null;
    }
}
