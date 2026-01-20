package com.enterprise.knowledge.controller;

import com.enterprise.common.core.domain.Result;
import com.enterprise.common.core.ratelimit.RateLimit;
import com.enterprise.common.core.ratelimit.RateLimit.LimitType;
import com.enterprise.common.security.annotation.AuditLog;
import com.enterprise.common.security.annotation.RequiresAuthentication;
import com.enterprise.common.security.domain.SysUser;
import com.enterprise.common.security.service.UserService;
import com.enterprise.common.security.utils.SecurityUtils;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.http.Method;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.enterprise.knowledge.mapper.DocumentMapper;
import com.enterprise.knowledge.mapper.QAHistoryMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

/**
 * User Profile Controller
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User Profile", description = "User profile and avatar management APIs")
public class UserController {

    private final UserService userService;
    private final DocumentMapper documentMapper;
    private final QAHistoryMapper qaHistoryMapper;
    private final MinioClient minioClient;

    @Value("${minio.bucketName:enterprise-ai}")
    private String bucketName;

    @Value("${minio.endpoint:http://localhost:9000}")
    private String minioEndpoint;

    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList(
        "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"
    );
    private static final long MAX_FILE_SIZE = 2 * 1024 * 1024; // 2MB

    /**
     * Get current user profile
     */
    @GetMapping("/profile")
    @Operation(summary = "Get user profile", description = "Get current user's profile information")
    @RequiresAuthentication
    public Result<Map<String, Object>> getProfile() {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = userService.findById(userId);
        
        if (user == null) {
            return Result.error(404, "User not found");
        }
        
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("nickname", user.getNickname());
        profile.put("email", user.getEmail());
        profile.put("avatar", user.getAvatar());
        profile.put("roles", userService.getUserRoles(userId));
        
        return Result.success(profile);
    }

    /**
     * Update user profile
     */
    @PutMapping("/profile")
    @Operation(summary = "Update user profile", description = "Update current user's profile information")
    @RequiresAuthentication
    @AuditLog(module = "User", operation = "UpdateProfile", businessType = AuditLog.BusinessType.UPDATE,
              description = "更新个人信息")
    public Result<Map<String, Object>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = userService.findById(userId);
        
        if (user == null) {
            return Result.error(404, "User not found");
        }
        
        // Update fields
        if (request.getNickname() != null) {
            user.setNickname(request.getNickname());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        
        userService.updateUser(user);
        
        log.info("User profile updated: userId={}", userId);
        
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("nickname", user.getNickname());
        profile.put("email", user.getEmail());
        profile.put("avatar", user.getAvatar());
        
        return Result.success(profile);
    }

    /**
     * Upload user avatar
     * 限流：每用户每分钟最多 3 次上传
     */
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload avatar", description = "Upload user avatar image")
    @RequiresAuthentication
    @AuditLog(module = "User", operation = "UploadAvatar", businessType = AuditLog.BusinessType.UPDATE,
              description = "上传头像")
    @RateLimit(limit = 3, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.USER,
               message = "头像上传过于频繁，请稍后再试")
    public Result<Map<String, String>> uploadAvatar(
            @Parameter(description = "Avatar image file") @RequestParam("file") MultipartFile file) {
        
        Long userId = SecurityUtils.getCurrentUserId();
        
        // Validate file
        if (file.isEmpty()) {
            return Result.error(400, "请选择要上传的图片");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            return Result.error(400, "只支持 JPG、PNG、GIF、WebP 格式的图片");
        }
        
        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.error(400, "图片大小不能超过 2MB");
        }
        
        try {
            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".") 
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : ".jpg";
            String objectName = "avatars/" + userId + "/" + UUID.randomUUID() + extension;
            
            // Upload to MinIO
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                    PutObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .stream(inputStream, file.getSize(), -1)
                        .contentType(contentType)
                        .build()
                );
            }
            
            // Generate avatar URL
            String avatarUrl = minioEndpoint + "/" + bucketName + "/" + objectName;
            
            // Update user avatar in database
            SysUser user = userService.findById(userId);
            if (user != null) {
                user.setAvatar(avatarUrl);
                userService.updateUser(user);
            }
            
            log.info("Avatar uploaded successfully: userId={}, path={}", userId, objectName);
            
            Map<String, String> result = new HashMap<>();
            result.put("avatarUrl", avatarUrl);
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("Failed to upload avatar: userId={}", userId, e);
            return Result.error(500, "头像上传失败，请稍后重试");
        }
    }

    /**
     * Change password
     */
    @PostMapping("/change-password")
    @Operation(summary = "Change password", description = "Change current user's password")
    @RequiresAuthentication
    @AuditLog(module = "User", operation = "ChangePassword", businessType = AuditLog.BusinessType.UPDATE,
              description = "修改密码")
    @RateLimit(limit = 5, window = 1, timeUnit = TimeUnit.MINUTES, type = LimitType.USER,
               message = "密码修改尝试过于频繁，请稍后再试")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = userService.findById(userId);
        
        if (user == null) {
            return Result.error(404, "User not found");
        }
        
        // Validate old password
        if (!userService.validatePassword(request.getOldPassword(), user.getPassword())) {
            return Result.error(400, "原密码不正确");
        }
        
        // Update password
        String encodedPassword = userService.encodePassword(request.getNewPassword());
        user.setPassword(encodedPassword);
        userService.updateUser(user);
        
        log.info("Password changed successfully: userId={}", userId);
        
        return Result.success();
    }

    /**
     * Get user statistics
     */
    @GetMapping("/statistics")
    @Operation(summary = "Get user statistics", description = "Get current user's usage statistics")
    @RequiresAuthentication
    public Result<Map<String, Object>> getStatistics() {
        Long userId = SecurityUtils.getCurrentUserId();
        
        // Get actual statistics from database
        Map<String, Object> stats = new HashMap<>();
        
        // Count documents uploaded by user
        Long documentsCount = documentMapper.selectCount(
            new LambdaQueryWrapper<com.enterprise.knowledge.domain.entity.Document>()
                .eq(com.enterprise.knowledge.domain.entity.Document::getUploaderId, userId)
        );
        stats.put("documentsUploaded", documentsCount);
        
        // Count questions asked by user
        Long questionsCount = qaHistoryMapper.selectCount(
            new LambdaQueryWrapper<com.enterprise.knowledge.domain.entity.QAHistory>()
                .eq(com.enterprise.knowledge.domain.entity.QAHistory::getUserId, userId)
        );
        stats.put("questionsAsked", questionsCount);
        
        // Calculate total tokens used
        // TODO: Add tokens_used column to qa_history if not exists
        stats.put("tokensUsed", 0);
        
        // Get login days (from user's create_time to now)
        SysUser user = userService.getUserById(userId);
        if (user != null && user.getCreateTime() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                user.getCreateTime().toLocalDate(), 
                LocalDateTime.now().toLocalDate()
            ) + 1;
            stats.put("loginDays", days);
        } else {
            stats.put("loginDays", 1);
        }
        
        // Tasks created (placeholder - would need task service integration)
        stats.put("tasksCreated", 0);
        
        return Result.success(stats);
    }

    /**
     * Get user activity logs
     */
    @GetMapping("/activity-logs")
    @Operation(summary = "Get activity logs", description = "Get current user's activity logs")
    @RequiresAuthentication
    public Result<Map<String, Object>> getActivityLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        
        // Get activity logs from QA history and document uploads
        List<Map<String, Object>> activities = new java.util.ArrayList<>();
        
        // Get recent QA activities
        List<com.enterprise.knowledge.domain.entity.QAHistory> qaHistory = qaHistoryMapper.selectList(
            new LambdaQueryWrapper<com.enterprise.knowledge.domain.entity.QAHistory>()
                .eq(com.enterprise.knowledge.domain.entity.QAHistory::getUserId, userId)
                .orderByDesc(com.enterprise.knowledge.domain.entity.QAHistory::getCreatedAt)
                .last("LIMIT " + size)
        );
        
        for (com.enterprise.knowledge.domain.entity.QAHistory qa : qaHistory) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("type", "QA");
            activity.put("action", "Asked a question");
            activity.put("detail", qa.getQuestion().length() > 50 ? 
                qa.getQuestion().substring(0, 50) + "..." : qa.getQuestion());
            activity.put("timestamp", qa.getCreatedAt());
            activities.add(activity);
        }
        
        // Get recent document uploads
        List<com.enterprise.knowledge.domain.entity.Document> documents = documentMapper.selectList(
            new LambdaQueryWrapper<com.enterprise.knowledge.domain.entity.Document>()
                .eq(com.enterprise.knowledge.domain.entity.Document::getUploaderId, userId)
                .orderByDesc(com.enterprise.knowledge.domain.entity.Document::getCreateTime)
                .last("LIMIT " + size)
        );
        
        for (com.enterprise.knowledge.domain.entity.Document doc : documents) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("type", "DOCUMENT");
            activity.put("action", "Uploaded document");
            activity.put("detail", doc.getTitle());
            activity.put("timestamp", doc.getCreateTime());
            activities.add(activity);
        }
        
        // Sort by timestamp descending
        activities.sort((a, b) -> {
            LocalDateTime ta = (LocalDateTime) a.get("timestamp");
            LocalDateTime tb = (LocalDateTime) b.get("timestamp");
            return tb.compareTo(ta);
        });
        
        // Limit to requested size
        if (activities.size() > size) {
            activities = activities.subList(0, size);
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("content", activities);
        result.put("totalElements", activities.size());
        result.put("page", page);
        result.put("size", size);
        
        return Result.success(result);
    }

    // Request DTOs
    @Data
    public static class UpdateProfileRequest {
        @Size(max = 50, message = "昵称不能超过50个字符")
        private String nickname;
        
        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱不能超过100个字符")
        private String email;
        
        @Size(max = 20, message = "手机号不能超过20个字符")
        private String phone;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank(message = "原密码不能为空")
        private String oldPassword;
        
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 50, message = "密码长度必须在6-50个字符之间")
        private String newPassword;
    }
}
