package com.enterprise.knowledge.service;

/**
 * 告警服务接口
 *
 * @author Enterprise AI Team
 */
public interface AlertService {

    /**
     * 发送系统异常告警
     *
     * @param errorType 错误类型
     * @param errorMessage 错误信息
     * @param stackTrace 堆栈跟踪
     */
    void sendSystemErrorAlert(String errorType, String errorMessage, String stackTrace);

    /**
     * 发送任务失败告警
     *
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param errorMessage 错误信息
     */
    void sendTaskFailureAlert(Long taskId, String taskName, String errorMessage);

    /**
     * 发送服务健康告警
     *
     * @param serviceName 服务名称
     * @param status 状态
     * @param details 详情
     */
    void sendHealthAlert(String serviceName, String status, String details);

    /**
     * 发送安全告警
     *
     * @param alertType 告警类型 (如：多次登录失败、异常IP访问)
     * @param userId 用户ID
     * @param details 详情
     */
    void sendSecurityAlert(String alertType, Long userId, String details);

    /**
     * 发送资源告警
     *
     * @param resourceType 资源类型 (CPU, Memory, Disk)
     * @param currentValue 当前值
     * @param threshold 阈值
     */
    void sendResourceAlert(String resourceType, double currentValue, double threshold);

    /**
     * 发送 AI 服务告警
     *
     * @param serviceName AI 服务名称
     * @param errorCode 错误代码
     * @param errorMessage 错误信息
     */
    void sendAIServiceAlert(String serviceName, String errorCode, String errorMessage);
}
