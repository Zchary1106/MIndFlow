package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.CustomAgent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 自定义 Agent Mapper
 * 
 * @author Enterprise AI Team
 */
@Mapper
public interface CustomAgentMapper extends BaseMapper<CustomAgent> {

    /**
     * 查询用户可见的 Agent 列表
     * 包括用户自己创建的和公开的
     */
    @Select("""
        SELECT * FROM custom_agent 
        WHERE deleted = 0 
        AND (creator_id = #{userId} OR is_public = 1)
        ORDER BY created_at DESC
    """)
    List<CustomAgent> selectVisibleAgents(@Param("userId") Long userId);

    /**
     * 查询公开的 Agent 列表
     */
    @Select("""
        SELECT * FROM custom_agent 
        WHERE deleted = 0 AND is_public = 1 AND status = 'active'
        ORDER BY created_at DESC
    """)
    List<CustomAgent> selectPublicAgents();

    /**
     * 查询用户创建的 Agent 列表
     */
    @Select("""
        SELECT * FROM custom_agent 
        WHERE deleted = 0 AND creator_id = #{userId}
        ORDER BY created_at DESC
    """)
    List<CustomAgent> selectByCreatorId(@Param("userId") Long userId);
}
