package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.Document;
import org.apache.ibatis.annotations.Mapper;

/**
 * Document Mapper
 */
@Mapper
public interface DocumentMapper extends BaseMapper<Document> {
}
