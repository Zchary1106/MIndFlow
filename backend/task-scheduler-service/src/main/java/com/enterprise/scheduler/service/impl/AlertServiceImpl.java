package com.enterprise.scheduler.service.impl;

import com.enterprise.scheduler.service.AlertService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 告警服务实现
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
public class AlertServiceImpl implements AlertService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@enterprise.com}")
    private String fromEmail;

    @Value("${alert.admin.email:admin@enterprise.com}")
    private String adminEmail;

    @Value("${alert.enabled:false}")
    private boolean alertEnabled;

    @Override
    @Async
    public void sendSystemAlert(String title, String content) {
        if (!alertEnabled || mailSender == null) {
            log.info("Alert disabled or mail sender not configured, skipping: {}", title);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(adminEmail);
            message.setSubject("[SYSTEM ALERT] " + title);
            message.setText(content);

            mailSender.send(message);
            log.info("System alert sent: {}", title);
        } catch (Exception e) {
            log.error("Failed to send system alert: {}", e.getMessage(), e);
        }
    }

    @Override
    @Async
    public void sendTaskFailureAlert(Long taskId, String taskName, String error) {
        String title = "Task Execution Failed";
        String content = String.format(
                "Task execution has failed.\n\n" +
                "Task ID: %d\n" +
                "Task Name: %s\n" +
                "Error: %s\n\n" +
                "Please check the task logs for more details.",
                taskId, taskName, error
        );

        sendSystemAlert(title, content);
    }

    @Override
    @Async
    public void sendHealthCheckAlert(String serviceName, String status) {
        String title = "Service Health Check Alert";
        String content = String.format(
                "Service health check alert.\n\n" +
                "Service: %s\n" +
                "Status: %s\n\n" +
                "Please investigate immediately.",
                serviceName, status
        );

        sendSystemAlert(title, content);
    }
}
