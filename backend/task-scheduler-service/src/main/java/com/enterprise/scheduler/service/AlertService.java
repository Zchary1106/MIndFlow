package com.enterprise.scheduler.service;

/**
 * 告警服务接口
 *
 * @author Enterprise AI Team
 */
public interface AlertService {

    /**
     * 发送系统告警
     *
     * @param title   告警标题
     * @param content 告警内容
     */
    void sendSystemAlert(String title, String content);

    /**
     * 发送任务失败告警
     *
     * @param taskId   任务ID
     * @param taskName 任务名称
     * @param error    错误信息
     */
    void sendTaskFailureAlert(Long taskId, String taskName, String error);

    /**
     * 发送健康检查告警
     *
     * @param serviceName 服务名称
     * @param status      状态
     */
    void sendHealthCheckAlert(String serviceName, String status);
}
