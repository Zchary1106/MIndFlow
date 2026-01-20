package com.enterprise.knowledge.service.impl;

import com.enterprise.knowledge.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.File;
import java.util.Map;

/**
 * 邮件服务实现
 *
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username:noreply@enterprise.com}")
    private String from;

    @Value("${email.enabled:false}")
    private boolean emailEnabled;

    @Override
    @Async
    public void sendSimpleMail(String to, String subject, String content) {
        if (!emailEnabled) {
            log.info("[Email Disabled] Would send to: {}, subject: {}", to, subject);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(content);
            
            mailSender.send(message);
            log.info("Simple mail sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send simple mail to: {}", to, e);
        }
    }

    @Override
    @Async
    public void sendHtmlMail(String to, String subject, String htmlContent) {
        if (!emailEnabled) {
            log.info("[Email Disabled] Would send HTML mail to: {}, subject: {}", to, subject);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            
            mailSender.send(message);
            log.info("HTML mail sent to: {}", to);
        } catch (MessagingException e) {
            log.error("Failed to send HTML mail to: {}", to, e);
        }
    }

    @Override
    @Async
    public void sendTemplateMail(String to, String subject, String templateName, Map<String, Object> variables) {
        if (!emailEnabled) {
            log.info("[Email Disabled] Would send template mail to: {}, template: {}", to, templateName);
            return;
        }

        try {
            Context context = new Context();
            context.setVariables(variables);
            String htmlContent = templateEngine.process(templateName, context);
            
            sendHtmlMail(to, subject, htmlContent);
        } catch (Exception e) {
            log.error("Failed to send template mail to: {}", to, e);
        }
    }

    @Override
    @Async
    public void sendBatchMail(String[] toList, String subject, String content) {
        if (!emailEnabled) {
            log.info("[Email Disabled] Would send batch mail to {} recipients", toList.length);
            return;
        }

        for (String to : toList) {
            sendSimpleMail(to, subject, content);
        }
    }

    @Override
    @Async
    public void sendMailWithAttachment(String to, String subject, String content, String attachmentPath) {
        if (!emailEnabled) {
            log.info("[Email Disabled] Would send mail with attachment to: {}", to);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content);
            
            FileSystemResource file = new FileSystemResource(new File(attachmentPath));
            helper.addAttachment(file.getFilename(), file);
            
            mailSender.send(message);
            log.info("Mail with attachment sent to: {}", to);
        } catch (MessagingException e) {
            log.error("Failed to send mail with attachment to: {}", to, e);
        }
    }
}
