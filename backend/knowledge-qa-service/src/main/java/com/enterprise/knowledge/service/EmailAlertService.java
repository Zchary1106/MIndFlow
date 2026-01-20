package com.enterprise.knowledge.service;

import com.enterprise.knowledge.domain.entity.DeadLetterRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Email Alert Service
 * Sends alert emails for dead letters and system notifications
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailAlertService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@enterprise.com}")
    private String fromEmail;

    @Value("${alert.email.recipients:admin@enterprise.com}")
    private String alertRecipients;

    @Value("${alert.email.enabled:true}")
    private boolean alertEnabled;

    /**
     * Send dead letter alert email
     */
    @Async
    public void sendDeadLetterAlert(DeadLetterRecord record) {
        if (!alertEnabled) {
            log.info("Email alert disabled, skipping dead letter alert");
            return;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(alertRecipients.split(","));
            helper.setSubject("🚨 [Dead Letter Alert] Message Processing Failed - " + record.getOriginalQueue());
            helper.setText(buildDeadLetterEmailContent(record), true);

            mailSender.send(mimeMessage);
            log.info("Dead letter alert email sent for record: {}", record.getId());

        } catch (MessagingException e) {
            log.error("Failed to send dead letter alert email: {}", e.getMessage(), e);
        }
    }

    /**
     * Send simple alert email
     */
    @Async
    public void sendSimpleAlert(String subject, String content) {
        if (!alertEnabled) {
            log.info("Email alert disabled, skipping alert: {}", subject);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(alertRecipients.split(","));
            message.setSubject(subject);
            message.setText(content);

            mailSender.send(message);
            log.info("Alert email sent: {}", subject);

        } catch (Exception e) {
            log.error("Failed to send alert email: {}", e.getMessage(), e);
        }
    }

    /**
     * Send batch dead letter summary
     */
    @Async
    public void sendDeadLetterSummary(long pendingCount) {
        if (!alertEnabled || pendingCount == 0) {
            return;
        }

        String subject = String.format("⚠️ [Daily Summary] %d Pending Dead Letters", pendingCount);
        String content = String.format("""
            Dead Letter Summary Report
            ==========================
            
            Pending Messages: %d
            
            Please review and handle these messages in the admin portal.
            
            ---
            MindFlow
            """, pendingCount);

        sendSimpleAlert(subject, content);
    }

    /**
     * Build HTML email content for dead letter alert
     */
    private String buildDeadLetterEmailContent(DeadLetterRecord record) {
        return String.format("""
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: #dc3545; color: white; padding: 15px; border-radius: 5px 5px 0 0; }
                    .content { background: #f8f9fa; padding: 20px; border: 1px solid #dee2e6; }
                    .field { margin-bottom: 15px; }
                    .label { font-weight: bold; color: #495057; }
                    .value { background: white; padding: 10px; border-radius: 3px; margin-top: 5px; 
                             border: 1px solid #dee2e6; word-break: break-all; }
                    .footer { padding: 15px; text-align: center; color: #6c757d; font-size: 12px; }
                    .btn { display: inline-block; padding: 10px 20px; background: #007bff; 
                           color: white; text-decoration: none; border-radius: 5px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h2>🚨 Dead Letter Alert</h2>
                    </div>
                    <div class="content">
                        <div class="field">
                            <div class="label">Record ID:</div>
                            <div class="value">%d</div>
                        </div>
                        <div class="field">
                            <div class="label">Original Queue:</div>
                            <div class="value">%s</div>
                        </div>
                        <div class="field">
                            <div class="label">Message Type:</div>
                            <div class="value">%s</div>
                        </div>
                        <div class="field">
                            <div class="label">Failure Reason:</div>
                            <div class="value">%s</div>
                        </div>
                        <div class="field">
                            <div class="label">Retry Count:</div>
                            <div class="value">%d</div>
                        </div>
                        <div class="field">
                            <div class="label">Time:</div>
                            <div class="value">%s</div>
                        </div>
                        <div class="field">
                            <div class="label">Message Body (truncated):</div>
                            <div class="value"><pre>%s</pre></div>
                        </div>
                    </div>
                    <div class="footer">
                        <p>Please handle this message in the admin portal.</p>
                        <p>MindFlow - Automated Alert</p>
                    </div>
                </div>
            </body>
            </html>
            """,
                record.getId(),
                record.getOriginalQueue(),
                record.getMessageType(),
                record.getFailureReason(),
                record.getRetryCount(),
                record.getCreatedAt(),
                truncateMessage(record.getMessageBody(), 500)
        );
    }

    /**
     * Truncate message for email display
     */
    private String truncateMessage(String message, int maxLength) {
        if (message == null) return "N/A";
        if (message.length() <= maxLength) return escapeHtml(message);
        return escapeHtml(message.substring(0, maxLength)) + "...";
    }

    /**
     * Escape HTML special characters
     */
    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
}
