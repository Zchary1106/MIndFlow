package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.QAHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * QA History Mapper
 */
@Mapper
public interface QAHistoryMapper extends BaseMapper<QAHistory> {
}
