package com.enterprise.knowledge.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.enterprise.knowledge.domain.dto.CustomAgentDTO;
import com.enterprise.knowledge.domain.entity.CustomAgent;
import com.enterprise.knowledge.domain.vo.CustomAgentVO;

import java.util.List;

/**
 * 自定义 Agent 服务接口
 * 
 * @author Enterprise AI Team
 */
public interface CustomAgentService extends IService<CustomAgent> {

    /**
     * 创建自定义 Agent
     */
    CustomAgentVO createAgent(CustomAgentDTO dto, Long userId);

    /**
     * 更新自定义 Agent
     */
    CustomAgentVO updateAgent(Long id, CustomAgentDTO dto, Long userId);

    /**
     * 删除自定义 Agent
     */
    boolean deleteAgent(Long id, Long userId);

    /**
     * 获取 Agent 详情
     */
    CustomAgentVO getAgentById(Long id);

    /**
     * 获取用户可见的 Agent 列表
     */
    List<CustomAgentVO> getVisibleAgents(Long userId);

    /**
     * 获取用户创建的 Agent 列表
     */
    List<CustomAgentVO> getMyAgents(Long userId);

    /**
     * 获取公开的 Agent 列表
     */
    List<CustomAgentVO> getPublicAgents();

    /**
     * 发布/取消发布 Agent
     */
    boolean publishAgent(Long id, boolean isPublic, Long userId);

    /**
     * 启用/禁用 Agent
     */
    boolean setAgentStatus(Long id, String status, Long userId);
}
