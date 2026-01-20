package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.AlertService;
import com.enterprise.knowledge.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 告警服务实现
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertServiceImpl implements AlertService {

    private final EmailService emailService;
    private final StringRedisTemplate redisTemplate;

    @Value("${alert.recipients:admin@enterprise.com}")
    private String[] alertRecipients;

    @Value("${alert.enabled:true}")
    private boolean alertEnabled;

    @Value("${alert.rate-limit-minutes:5}")
    private int rateLimitMinutes;

    private static final String ALERT_RATE_LIMIT_KEY = "alert:rate-limit:";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void sendSystemErrorAlert(String errorType, String errorMessage, String stackTrace) {
        if (!shouldSendAlert("system:" + errorType)) {
            log.debug("Alert rate limited for system error: {}", errorType);
            return;
        }

        String subject = "🚨 [系统告警] " + errorType;
        String content = buildSystemErrorContent(errorType, errorMessage, stackTrace);
        
        sendAlert(subject, content);
        log.warn("System error alert sent: {}", errorType);
    }

    @Override
    public void sendTaskFailureAlert(Long taskId, String taskName, String errorMessage) {
        if (!shouldSendAlert("task:" + taskId)) {
            log.debug("Alert rate limited for task: {}", taskId);
            return;
        }

        String subject = "⚠️ [任务失败] " + taskName;
        String content = buildTaskFailureContent(taskId, taskName, errorMessage);
        
        sendAlert(subject, content);
        log.warn("Task failure alert sent for task: {}", taskName);
    }

    @Override
    public void sendHealthAlert(String serviceName, String status, String details) {
        if (!shouldSendAlert("health:" + serviceName)) {
            log.debug("Alert rate limited for health check: {}", serviceName);
            return;
        }

        String subject = "🏥 [健康检查] " + serviceName + " - " + status;
        String content = buildHealthAlertContent(serviceName, status, details);
        
        sendAlert(subject, content);
        log.warn("Health alert sent for service: {}", serviceName);
    }

    @Override
    public void sendSecurityAlert(String alertType, Long userId, String details) {
        // 安全告警不做频率限制
        String subject = "🔐 [安全告警] " + alertType;
        String content = buildSecurityAlertContent(alertType, userId, details);
        
        sendAlert(subject, content);
        log.warn("Security alert sent: {} for user: {}", alertType, userId);
    }

    @Override
    public void sendResourceAlert(String resourceType, double currentValue, double threshold) {
        if (!shouldSendAlert("resource:" + resourceType)) {
            log.debug("Alert rate limited for resource: {}", resourceType);
            return;
        }

        String subject = "📊 [资源告警] " + resourceType + " 使用率过高";
        String content = buildResourceAlertContent(resourceType, currentValue, threshold);
        
        sendAlert(subject, content);
        log.warn("Resource alert sent: {} at {}%", resourceType, currentValue);
    }

    @Override
    public void sendAIServiceAlert(String serviceName, String errorCode, String errorMessage) {
        if (!shouldSendAlert("ai:" + serviceName + ":" + errorCode)) {
            log.debug("Alert rate limited for AI service: {}", serviceName);
            return;
        }

        String subject = "🤖 [AI 服务告警] " + serviceName;
        String content = buildAIServiceAlertContent(serviceName, errorCode, errorMessage);
        
        sendAlert(subject, content);
        log.warn("AI service alert sent: {} - {}", serviceName, errorCode);
    }

    /**
     * 检查是否应该发送告警（频率限制）
     */
    private boolean shouldSendAlert(String alertKey) {
        if (!alertEnabled) {
            return false;
        }

        String key = ALERT_RATE_LIMIT_KEY + alertKey.hashCode();
        Boolean exists = redisTemplate.hasKey(key);
        
        if (Boolean.TRUE.equals(exists)) {
            return false;
        }

        // 设置频率限制
        redisTemplate.opsForValue().set(key, "1", rateLimitMinutes, TimeUnit.MINUTES);
        return true;
    }

    /**
     * 发送告警邮件
     */
    private void sendAlert(String subject, String content) {
        if (!alertEnabled || alertRecipients == null || alertRecipients.length == 0) {
            log.info("[Alert Disabled] {}: {}", subject, content.substring(0, Math.min(100, content.length())));
            return;
        }

        emailService.sendBatchMail(alertRecipients, subject, content);
    }

    /**
     * 构建系统错误告警内容
     */
    private String buildSystemErrorContent(String errorType, String errorMessage, String stackTrace) {
        return String.format("""
            =====================================
            企业 AI 平台 - 系统错误告警
            =====================================
            
            时间: %s
            错误类型: %s
            错误信息: %s
            
            堆栈跟踪:
            %s
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            errorType,
            errorMessage,
            stackTrace != null ? stackTrace : "N/A"
        );
    }

    /**
     * 构建任务失败告警内容
     */
    private String buildTaskFailureContent(Long taskId, String taskName, String errorMessage) {
        return String.format("""
            =====================================
            企业 AI 平台 - 任务失败告警
            =====================================
            
            时间: %s
            任务ID: %d
            任务名称: %s
            错误信息: %s
            
            请登录系统查看详情并处理。
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            taskId,
            taskName,
            errorMessage
        );
    }

    /**
     * 构建健康检查告警内容
     */
    private String buildHealthAlertContent(String serviceName, String status, String details) {
        return String.format("""
            =====================================
            企业 AI 平台 - 服务健康检查告警
            =====================================
            
            时间: %s
            服务名称: %s
            状态: %s
            详情: %s
            
            请及时检查服务状态。
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            serviceName,
            status,
            details
        );
    }

    /**
     * 构建安全告警内容
     */
    private String buildSecurityAlertContent(String alertType, Long userId, String details) {
        return String.format("""
            =====================================
            企业 AI 平台 - 安全告警
            =====================================
            
            ⚠️ 安全事件检测 ⚠️
            
            时间: %s
            告警类型: %s
            用户ID: %s
            详情: %s
            
            请立即检查并采取必要措施。
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            alertType,
            userId != null ? userId.toString() : "未知",
            details
        );
    }

    /**
     * 构建资源告警内容
     */
    private String buildResourceAlertContent(String resourceType, double currentValue, double threshold) {
        return String.format("""
            =====================================
            企业 AI 平台 - 资源使用告警
            =====================================
            
            时间: %s
            资源类型: %s
            当前使用率: %.2f%%
            告警阈值: %.2f%%
            
            资源使用率已超过阈值，请及时处理。
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            resourceType,
            currentValue,
            threshold
        );
    }

    /**
     * 构建 AI 服务告警内容
     */
    private String buildAIServiceAlertContent(String serviceName, String errorCode, String errorMessage) {
        return String.format("""
            =====================================
            企业 AI 平台 - AI 服务告警
            =====================================
            
            时间: %s
            服务名称: %s
            错误代码: %s
            错误信息: %s
            
            AI 服务出现异常，可能影响智能问答功能。
            
            =====================================
            此邮件由系统自动发送，请勿回复
            """,
            LocalDateTime.now().format(FORMATTER),
            serviceName,
            errorCode,
            errorMessage
        );
    }
}
