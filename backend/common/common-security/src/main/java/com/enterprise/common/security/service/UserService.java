package com.enterprise.common.security.service;

import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.domain.SysUser;

import java.util.Set;

/**
 * User Service Interface
 * Service for user authentication and authorization
 * 
 * @author Enterprise AI Team
 */
public interface UserService {

    /**
     * Find user by username
     *
     * @param username the username
     * @return user entity or null if not found
     */
    SysUser findByUsername(String username);

    /**
     * Find user by ID
     *
     * @param userId the user ID
     * @return user entity or null if not found
     */
    SysUser findById(Long userId);
    
    /**
     * Get user by ID (alias for findById)
     *
     * @param userId the user ID
     * @return user entity or null if not found
     */
    default SysUser getUserById(Long userId) {
        return findById(userId);
    }

    /**
     * Get user roles
     *
     * @param userId the user ID
     * @return set of role names
     */
    Set<String> getUserRoles(Long userId);

    /**
     * Get user permissions
     *
     * @param userId the user ID
     * @return set of permission strings
     */
    Set<String> getUserPermissions(Long userId);

    /**
     * Get login user from cache or database
     *
     * @param userId the user ID
     * @param token the JWT token
     * @return LoginUser object
     */
    LoginUser getLoginUser(Long userId, String token);

    /**
     * Cache login user
     *
     * @param loginUser the login user to cache
     */
    void cacheLoginUser(LoginUser loginUser);

    /**
     * Remove cached login user
     *
     * @param userId the user ID
     */
    void removeCachedLoginUser(Long userId);

    /**
     * Check if token is blacklisted (logged out)
     *
     * @param token the JWT token
     * @return true if blacklisted
     */
    boolean isTokenBlacklisted(String token);

    /**
     * Add token to blacklist (for logout)
     *
     * @param token the JWT token
     * @param expireSeconds seconds until token expires
     */
    void blacklistToken(String token, long expireSeconds);

    /**
     * Validate user password
     *
     * @param rawPassword the raw password
     * @param encodedPassword the encoded password
     * @return true if password matches
     */
    boolean validatePassword(String rawPassword, String encodedPassword);

    /**
     * Encode password
     *
     * @param rawPassword the raw password
     * @return encoded password
     */
    String encodePassword(String rawPassword);

    /**
     * Update user information
     *
     * @param user the user entity to update
     */
    void updateUser(SysUser user);

    /**
     * Update last login info
     *
     * @param userId the user ID
     * @param ip the login IP
     */
    void updateLastLogin(Long userId, String ip);
    
    /**
     * Find or create user by OAuth2 info
     *
     * @param provider OAuth2 provider (google, microsoft, github)
     * @param providerId User's ID from OAuth2 provider
     * @param email User's email
     * @param name User's name
     * @param avatar User's avatar URL
     * @return SysUser entity
     */
    SysUser findOrCreateOAuth2User(String provider, String providerId, String email, String name, String avatar);
}
