package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.common.core.ratelimit.RateLimit;
import com.enterprise.common.core.ratelimit.RateLimit.LimitType;
import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.domain.SysUser;
import com.enterprise.common.security.jwt.JwtTokenProvider;
import com.enterprise.common.security.mapper.SysUserMapper;
import com.enterprise.common.security.annotation.RequirePermission;
import com.enterprise.common.security.annotation.RequireRole;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.service.UserService;
import com.enterprise.common.security.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Authentication Controller with Spring Security + JWT
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User authentication APIs with Spring Security + JWT")
public class AuthController {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;
    private final SysUserMapper sysUserMapper;

    /**
     * User login
     * 限流：每个 IP 每分钟最多 10 次登录尝试（防止暴力破解）
     */
    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user and return JWT token")
    @RateLimit(limit = 10, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.IP, 
               message = "登录尝试过于频繁，请1分钟后再试")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest) {
        log.info("User login attempt: username={}", request.getUsername());
        
        // Find user by username
        SysUser user = userService.findByUsername(request.getUsername());
        if (user == null) {
            return Result.error(401, "User not found");
        }
        
        // Check if user is enabled
        if (!user.isEnabled()) {
            return Result.error(403, "User account is disabled");
        }
        
        // Validate password
        if (!userService.validatePassword(request.getPassword(), user.getPassword())) {
            return Result.error(401, "Invalid username or password");
        }
        
        // Generate JWT tokens
        String accessToken = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getUsername());
        
        // Get user roles and permissions
        Set<String> roles = userService.getUserRoles(user.getId());
        Set<String> permissions = userService.getUserPermissions(user.getId());
        
        // Cache login user
        LoginUser loginUser = LoginUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .token(accessToken)
                .roles(roles)
                .permissions(permissions)
                .build();
        userService.cacheLoginUser(loginUser);
        
        // Update last login
        String ip = getClientIp(httpRequest);
        userService.updateLastLogin(user.getId(), ip);
        
        // Build response
        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", jwtTokenProvider.getExpiration() / 1000);
        
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());
        userInfo.put("email", user.getEmail());
        userInfo.put("avatar", user.getAvatar());
        userInfo.put("roles", roles);
        userInfo.put("permissions", permissions);
        data.put("user", userInfo);
        
        log.info("User {} logged in successfully", user.getUsername());
        return Result.success(data);
    }

    /**
     * User logout
     */
    @PostMapping("/logout")
    @RequiresAuthentication
    @Operation(summary = "User logout", description = "Invalidate current user session")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        log.info("User logout");
        
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser != null) {
            // Remove cached user
            userService.removeCachedLoginUser(loginUser.getUserId());
            
            // Blacklist the token
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                // Blacklist for remaining token lifetime
                userService.blacklistToken(token, jwtTokenProvider.getExpiration() / 1000);
            }
        }
        
        // Clear security context
        SecurityUtils.clearContext();
        
        return Result.success();
    }

    /**
     * Get current user info
     */
    @GetMapping("/me")
    @RequiresAuthentication
    @Operation(summary = "Get current user", description = "Get current authenticated user information")
    public Result<Map<String, Object>> getCurrentUser() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        
        if (loginUser == null) {
            return Result.error(401, "Not authenticated");
        }
        
        Map<String, Object> user = new HashMap<>();
        user.put("id", loginUser.getUserId());
        user.put("username", loginUser.getUsername());
        user.put("nickname", loginUser.getNickname());
        user.put("email", loginUser.getEmail());
        user.put("avatar", loginUser.getAvatar());
        user.put("roles", loginUser.getRoles());
        user.put("permissions", loginUser.getPermissions());
        
        return Result.success(user);
    }

    /**
     * Refresh token
     */
    @PostMapping("/refresh")
    @Operation(summary = "Refresh token", description = "Refresh JWT token")
    public Result<Map<String, Object>> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        
        String refreshToken = request.getRefreshToken();
        
        // Validate refresh token
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            return Result.error(401, "Invalid or expired refresh token");
        }
        
        // Check if it's a refresh token
        // In production, add a "type" claim to distinguish access/refresh tokens
        
        Long userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        String username = jwtTokenProvider.getUsernameFromToken(refreshToken);
        
        if (userId == null || username == null) {
            return Result.error(401, "Invalid refresh token");
        }
        
        // Generate new access token
        String newAccessToken = jwtTokenProvider.generateToken(userId, username);
        
        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", newAccessToken);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", jwtTokenProvider.getExpiration() / 1000);
        
        return Result.success(data);
    }

    /**
     * User registration
     */
    @PostMapping("/register")
    @Operation(summary = "User registration", description = "Register a new user")
    @RateLimit(limit = 5, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.IP,
            message = "注册请求过于频繁，请稍后再试")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("User registration: username={}, email={}", request.getUsername(), request.getEmail());
        
        // Check if username exists
        if (sysUserMapper.countByUsername(request.getUsername()) > 0) {
            return Result.error(400, "用户名已存在");
        }
        
        // Check if email exists
        if (request.getEmail() != null && sysUserMapper.countByEmail(request.getEmail()) > 0) {
            return Result.error(400, "邮箱已被注册");
        }
        
        // Create new user
        SysUser newUser = new SysUser();
        newUser.setUsername(request.getUsername());
        newUser.setPassword(userService.encodePassword(request.getPassword()));
        newUser.setEmail(request.getEmail());
        newUser.setNickname(request.getNickname() != null ? request.getNickname() : request.getUsername());
        newUser.setRole("USER");  // 默认普通用户
        newUser.setStatus(1);     // 默认启用
        
        try {
            sysUserMapper.insertUser(newUser);
            log.info("User registered successfully: id={}, username={}", newUser.getId(), newUser.getUsername());
            
            Map<String, Object> data = new HashMap<>();
            data.put("id", newUser.getId());
            data.put("username", newUser.getUsername());
            data.put("email", newUser.getEmail());
            data.put("message", "注册成功，请登录");
            
            return Result.success(data);
        } catch (Exception e) {
            log.error("Failed to register user: {}", e.getMessage(), e);
            return Result.error(500, "注册失败，请稍后重试");
        }
    }

    /**
     * Change password
     */
    @PostMapping("/password/change")
    @RequiresAuthentication
    @Operation(summary = "Change password", description = "Change user password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        
        if (loginUser == null) {
            return Result.error(401, "未登录");
        }
        
        log.info("Changing password for user: {}", loginUser.getUsername());
        
        // Validate new password
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return Result.error(400, "新密码与确认密码不一致");
        }
        
        // Validate old password
        SysUser user = userService.findById(loginUser.getUserId());
        if (!userService.validatePassword(request.getOldPassword(), user.getPassword())) {
            return Result.error(400, "原密码错误");
        }
        
        // Update password in database
        try {
            String encodedPassword = userService.encodePassword(request.getNewPassword());
            sysUserMapper.updatePassword(loginUser.getUserId(), encodedPassword);
            log.info("Password changed successfully for user: {}", loginUser.getUsername());
            return Result.success();
        } catch (Exception e) {
            log.error("Failed to change password: {}", e.getMessage(), e);
            return Result.error(500, "修改密码失败，请稍后重试");
        }
    }

    /**
     * Admin only endpoint example
     */
    @GetMapping("/admin/users")
    @RequireRole("ADMIN")
    @RequirePermission("system:user:list")
    @Operation(summary = "List users (Admin)", description = "List all users - admin only")
    public Result<String> listUsers() {
        return Result.success("Admin access granted - user list would be here");
    }

    /**
     * Get client IP address
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // Multiple IPs - take the first one
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    // ==================== Request DTOs ====================

    @Data
    public static class LoginRequest {
        @NotBlank(message = "Username cannot be empty")
        private String username;
        
        @NotBlank(message = "Password cannot be empty")
        private String password;
        
        private Boolean rememberMe = false;
    }

    @Data
    public static class RefreshTokenRequest {
        @NotBlank(message = "Refresh token cannot be empty")
        private String refreshToken;
    }

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "Username cannot be empty")
        private String username;
        
        @NotBlank(message = "Password cannot be empty")
        private String password;
        
        @NotBlank(message = "Email cannot be empty")
        private String email;
        
        private String nickname;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank(message = "Old password cannot be empty")
        private String oldPassword;
        
        @NotBlank(message = "New password cannot be empty")
        private String newPassword;
        
        @NotBlank(message = "Confirm password cannot be empty")
        private String confirmPassword;
    }
}
