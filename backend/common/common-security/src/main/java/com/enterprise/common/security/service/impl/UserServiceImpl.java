package com.enterprise.common.security.service.impl;

import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.domain.SysUser;
import com.enterprise.common.security.mapper.SysUserMapper;
import com.enterprise.common.security.service.UserService;
import com.enterprise.common.security.utils.PasswordUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * UserService 实现类
 * 使用 Redis 缓存登录用户和 Token 黑名单
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final StringRedisTemplate redisTemplate;
    private final SysUserMapper userMapper;

    private static final String LOGIN_USER_KEY = "login:user:";
    private static final String TOKEN_BLACKLIST_KEY = "token:blacklist:";
    
    // 开发模式默认管理员密码 (admin123 的 BCrypt 加密结果)
    private static final String DEV_ADMIN_PASSWORD = "$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/X.Y2aH4zyQrXK9Wq.";

    @Value("${app.dev-mode:false}")
    private boolean devMode;

    @Override
    public SysUser findByUsername(String username) {
        try {
            SysUser user = userMapper.selectByUsername(username);
            if (user != null) {
                return user;
            }
        } catch (Exception e) {
            log.warn("Database query failed, falling back to dev mode: {}", e.getMessage());
        }
        
        // 开发模式回退
        if (devMode && "admin".equals(username)) {
            return createDevAdmin();
        }
        return null;
    }

    @Override
    public SysUser findById(Long userId) {
        try {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                return user;
            }
        } catch (Exception e) {
            log.warn("Database query failed, falling back to dev mode: {}", e.getMessage());
        }
        
        // 开发模式回退
        if (devMode && userId != null && userId == 1L) {
            return createDevAdmin();
        }
        return null;
    }

    @Override
    public Set<String> getUserRoles(Long userId) {
        Set<String> roles = new HashSet<>();
        
        try {
            String role = userMapper.selectRoleByUserId(userId);
            if (role != null) {
                roles.add(role);
                // ADMIN 同时拥有 USER 角色
                if ("ADMIN".equals(role)) {
                    roles.add("USER");
                }
                return roles;
            }
        } catch (Exception e) {
            log.warn("Failed to get user roles from DB: {}", e.getMessage());
        }
        
        // 开发模式回退
        if (devMode && userId != null && userId == 1L) {
            roles.add("ADMIN");
            roles.add("USER");
        }
        return roles;
    }

    @Override
    public Set<String> getUserPermissions(Long userId) {
        Set<String> permissions = new HashSet<>();
        
        try {
            Set<String> dbPerms = userMapper.selectPermissionsByUserId(userId);
            if (dbPerms != null && !dbPerms.isEmpty()) {
                return dbPerms;
            }
        } catch (Exception e) {
            log.debug("No permission table configured, using role-based fallback");
        }
        
        // 基于角色的权限回退
        Set<String> roles = getUserRoles(userId);
        if (roles.contains("ADMIN")) {
            permissions.add("*:*:*"); // 管理员拥有所有权限
        } else if (roles.contains("MANAGER")) {
            permissions.add("document:*");
            permissions.add("qa:*");
            permissions.add("task:view");
        } else if (roles.contains("USER")) {
            permissions.add("document:view");
            permissions.add("document:upload");
            permissions.add("qa:ask");
        }
        return permissions;
    }

    @Override
    public LoginUser getLoginUser(Long userId, String token) {
        SysUser user = findById(userId);
        if (user == null || !user.isEnabled()) {
            return null;
        }
        
        Set<String> roles = getUserRoles(userId);
        Set<String> permissions = getUserPermissions(userId);
        
        return LoginUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .token(token)
                .roles(roles)
                .permissions(permissions)
                .build();
    }

    @Override
    public void cacheLoginUser(LoginUser loginUser) {
        String key = LOGIN_USER_KEY + loginUser.getUserId();
        redisTemplate.opsForValue().set(key, loginUser.getToken(), 24, TimeUnit.HOURS);
        log.debug("Cached login user: {}", loginUser.getUsername());
    }

    @Override
    public void removeCachedLoginUser(Long userId) {
        String key = LOGIN_USER_KEY + userId;
        redisTemplate.delete(key);
        log.debug("Removed cached login user: {}", userId);
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        String key = TOKEN_BLACKLIST_KEY + token.hashCode();
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public void blacklistToken(String token, long expireSeconds) {
        String key = TOKEN_BLACKLIST_KEY + token.hashCode();
        redisTemplate.opsForValue().set(key, "1", expireSeconds, TimeUnit.SECONDS);
        log.debug("Token blacklisted");
    }

    @Override
    public boolean validatePassword(String rawPassword, String encodedPassword) {
        return PasswordUtils.matches(rawPassword, encodedPassword);
    }

    @Override
    public String encodePassword(String rawPassword) {
        return PasswordUtils.encode(rawPassword);
    }

    @Override
    public void updateUser(SysUser user) {
        try {
            userMapper.updateUserInfo(
                    user.getId(),
                    user.getNickname(),
                    user.getEmail(),
                    user.getAvatar()
            );
            log.info("User {} profile updated successfully", user.getId());
        } catch (Exception e) {
            log.error("Failed to update user in database: {}", e.getMessage());
            throw new RuntimeException("Failed to update user profile", e);
        }
    }

    @Override
    public void updateLastLogin(Long userId, String ip) {
        try {
            userMapper.updateLastLogin(userId, ip, LocalDateTime.now());
            log.info("User {} logged in from IP: {}", userId, ip);
        } catch (Exception e) {
            log.warn("Failed to update last login: {}", e.getMessage());
        }
    }
    
    @Override
    public SysUser findOrCreateOAuth2User(String provider, String providerId, String email, String name, String avatar) {
        try {
            // 先尝试通过 email 查找
            SysUser user = userMapper.selectByEmail(email);
            if (user != null) {
                // 更新 OAuth2 信息
                user.setOauth2Provider(provider);
                user.setOauth2Id(providerId);
                if (avatar != null) {
                    user.setAvatar(avatar);
                }
                userMapper.updateOAuth2Info(user.getId(), provider, providerId, avatar);
                return user;
            }
            
            // 创建新用户
            user = new SysUser();
            user.setUsername(email.split("@")[0] + "_" + provider);
            user.setEmail(email);
            user.setNickname(name != null ? name : email.split("@")[0]);
            user.setAvatar(avatar);
            user.setRole("USER");
            user.setStatus(1);
            user.setOauth2Provider(provider);
            user.setOauth2Id(providerId);
            user.setCreateTime(LocalDateTime.now());
            
            userMapper.insertUser(user);
            return user;
        } catch (Exception e) {
            log.error("Failed to find or create OAuth2 user: {}", e.getMessage());
            
            // 开发模式回退
            if (devMode) {
                SysUser devUser = createDevAdmin();
                devUser.setEmail(email);
                devUser.setNickname(name);
                devUser.setAvatar(avatar);
                return devUser;
            }
            throw new RuntimeException("Failed to create OAuth2 user", e);
        }
    }

    /**
     * 创建开发模式管理员用户
     */
    private SysUser createDevAdmin() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword(DEV_ADMIN_PASSWORD);
        user.setNickname("Administrator");
        user.setEmail("admin@example.com");
        user.setRole("ADMIN");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        return user;
    }
}
