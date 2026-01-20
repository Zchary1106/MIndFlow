package com.enterprise.knowledge.audit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.audit.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * Audit Log Mapper
 * 
 * @author Enterprise AI Team
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
