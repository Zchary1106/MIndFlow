package com.enterprise.knowledge.service;

import java.util.Map;

/**
 * 邮件服务接口
 *
 * @author Enterprise AI Team
 */
public interface EmailService {

    /**
     * 发送简单文本邮件
     *
     * @param to      收件人
     * @param subject 主题
     * @param content 内容
     */
    void sendSimpleMail(String to, String subject, String content);

    /**
     * 发送 HTML 邮件
     *
     * @param to      收件人
     * @param subject 主题
     * @param htmlContent HTML 内容
     */
    void sendHtmlMail(String to, String subject, String htmlContent);

    /**
     * 发送模板邮件
     *
     * @param to           收件人
     * @param subject      主题
     * @param templateName 模板名称
     * @param variables    模板变量
     */
    void sendTemplateMail(String to, String subject, String templateName, Map<String, Object> variables);

    /**
     * 批量发送邮件
     *
     * @param toList  收件人列表
     * @param subject 主题
     * @param content 内容
     */
    void sendBatchMail(String[] toList, String subject, String content);

    /**
     * 发送带附件的邮件
     *
     * @param to           收件人
     * @param subject      主题
     * @param content      内容
     * @param attachmentPath 附件路径
     */
    void sendMailWithAttachment(String to, String subject, String content, String attachmentPath);
}
