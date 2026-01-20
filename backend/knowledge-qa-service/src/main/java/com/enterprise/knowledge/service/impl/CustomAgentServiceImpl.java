package com.enterprise.knowledge.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.knowledge.domain.dto.CustomAgentDTO;
import com.enterprise.knowledge.domain.entity.CustomAgent;
import com.enterprise.knowledge.domain.vo.CustomAgentVO;
import com.enterprise.knowledge.mapper.CustomAgentMapper;
import com.enterprise.knowledge.service.CustomAgentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 自定义 Agent 服务实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomAgentServiceImpl extends ServiceImpl<CustomAgentMapper, CustomAgent> 
        implements CustomAgentService {

    private final CustomAgentMapper customAgentMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public CustomAgentVO createAgent(CustomAgentDTO dto, Long userId) {
        CustomAgent agent = CustomAgent.builder()
            .name(dto.getName())
            .description(dto.getDescription())
            .type(dto.getType() != null ? dto.getType() : "custom")
            .systemPrompt(dto.getSystemPrompt())
            .temperature(dto.getTemperature() != null ? dto.getTemperature() : 0.7)
            .maxTokens(dto.getMaxTokens() != null ? dto.getMaxTokens() : 2000)
            .tools(toJson(dto.getTools()))
            .knowledgeBaseIds(toJson(dto.getKnowledgeBaseIds()))
            .welcomeMessage(dto.getWelcomeMessage())
            .icon(dto.getIcon())
            .color(dto.getColor())
            .isPublic(dto.getIsPublic() != null ? dto.getIsPublic() : false)
            .status(dto.getStatus() != null ? dto.getStatus() : "active")
            .creatorId(userId)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .deleted(false)
            .build();

        save(agent);
        log.info("Created custom agent: id={}, name={}, creator={}", agent.getId(), agent.getName(), userId);
        
        return convertToVO(agent);
    }

    @Override
    @Transactional
    public CustomAgentVO updateAgent(Long id, CustomAgentDTO dto, Long userId) {
        CustomAgent agent = getById(id);
        if (agent == null) {
            throw new BusinessException("Agent 不存在");
        }
        
        // 检查权限：只有创建者可以修改
        if (!agent.getCreatorId().equals(userId)) {
            throw new BusinessException("无权限修改此 Agent");
        }

        agent.setName(dto.getName());
        agent.setDescription(dto.getDescription());
        if (dto.getType() != null) {
            agent.setType(dto.getType());
        }
        agent.setSystemPrompt(dto.getSystemPrompt());
        if (dto.getTemperature() != null) {
            agent.setTemperature(dto.getTemperature());
        }
        if (dto.getMaxTokens() != null) {
            agent.setMaxTokens(dto.getMaxTokens());
        }
        if (dto.getTools() != null) {
            agent.setTools(toJson(dto.getTools()));
        }
        if (dto.getKnowledgeBaseIds() != null) {
            agent.setKnowledgeBaseIds(toJson(dto.getKnowledgeBaseIds()));
        }
        agent.setWelcomeMessage(dto.getWelcomeMessage());
        agent.setIcon(dto.getIcon());
        agent.setColor(dto.getColor());
        if (dto.getIsPublic() != null) {
            agent.setIsPublic(dto.getIsPublic());
        }
        if (dto.getStatus() != null) {
            agent.setStatus(dto.getStatus());
        }
        agent.setUpdatedAt(LocalDateTime.now());

        updateById(agent);
        log.info("Updated custom agent: id={}, name={}", id, agent.getName());
        
        return convertToVO(agent);
    }

    @Override
    @Transactional
    public boolean deleteAgent(Long id, Long userId) {
        CustomAgent agent = getById(id);
        if (agent == null) {
            throw new BusinessException("Agent 不存在");
        }
        
        // 检查权限：只有创建者可以删除
        if (!agent.getCreatorId().equals(userId)) {
            throw new BusinessException("无权限删除此 Agent");
        }

        boolean result = removeById(id);
        log.info("Deleted custom agent: id={}", id);
        return result;
    }

    @Override
    public CustomAgentVO getAgentById(Long id) {
        CustomAgent agent = getById(id);
        if (agent == null) {
            return null;
        }
        return convertToVO(agent);
    }

    @Override
    public List<CustomAgentVO> getVisibleAgents(Long userId) {
        List<CustomAgent> agents = customAgentMapper.selectVisibleAgents(userId);
        return agents.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
    }

    @Override
    public List<CustomAgentVO> getMyAgents(Long userId) {
        List<CustomAgent> agents = customAgentMapper.selectByCreatorId(userId);
        return agents.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
    }

    @Override
    public List<CustomAgentVO> getPublicAgents() {
        List<CustomAgent> agents = customAgentMapper.selectPublicAgents();
        return agents.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public boolean publishAgent(Long id, boolean isPublic, Long userId) {
        CustomAgent agent = getById(id);
        if (agent == null) {
            throw new BusinessException("Agent 不存在");
        }
        
        if (!agent.getCreatorId().equals(userId)) {
            throw new BusinessException("无权限操作此 Agent");
        }

        agent.setIsPublic(isPublic);
        agent.setUpdatedAt(LocalDateTime.now());
        return updateById(agent);
    }

    @Override
    @Transactional
    public boolean setAgentStatus(Long id, String status, Long userId) {
        CustomAgent agent = getById(id);
        if (agent == null) {
            throw new BusinessException("Agent 不存在");
        }
        
        if (!agent.getCreatorId().equals(userId)) {
            throw new BusinessException("无权限操作此 Agent");
        }

        agent.setStatus(status);
        agent.setUpdatedAt(LocalDateTime.now());
        return updateById(agent);
    }

    /**
     * 转换为 VO
     */
    private CustomAgentVO convertToVO(CustomAgent agent) {
        return CustomAgentVO.builder()
            .id(agent.getId())
            .name(agent.getName())
            .description(agent.getDescription())
            .type(agent.getType())
            .systemPrompt(agent.getSystemPrompt())
            .temperature(agent.getTemperature())
            .maxTokens(agent.getMaxTokens())
            .tools(fromJson(agent.getTools(), new TypeReference<List<String>>() {}))
            .knowledgeBaseIds(fromJson(agent.getKnowledgeBaseIds(), new TypeReference<List<Long>>() {}))
            .welcomeMessage(agent.getWelcomeMessage())
            .icon(agent.getIcon())
            .color(agent.getColor())
            .isPublic(agent.getIsPublic())
            .status(agent.getStatus())
            .creatorId(agent.getCreatorId())
            .createdAt(agent.getCreatedAt())
            .updatedAt(agent.getUpdatedAt())
            .build();
    }

    /**
     * 转换为 JSON
     */
    private String toJson(Object obj) {
        if (obj == null) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert to JSON", e);
            return "[]";
        }
    }

    /**
     * 从 JSON 转换
     */
    private <T> T fromJson(String json, TypeReference<T> typeRef) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON", e);
            return null;
        }
    }
}
