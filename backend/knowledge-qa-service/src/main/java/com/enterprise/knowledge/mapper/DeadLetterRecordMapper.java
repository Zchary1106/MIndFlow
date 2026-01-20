package com.enterprise.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.knowledge.domain.entity.DeadLetterRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Dead Letter Record Mapper
 * 
 * @author Enterprise AI Team
 */
@Mapper
public interface DeadLetterRecordMapper extends BaseMapper<DeadLetterRecord> {

    /**
     * Find all pending dead letters
     */
    @Select("SELECT * FROM dead_letter_record WHERE status = 'PENDING' ORDER BY created_at DESC")
    List<DeadLetterRecord> findAllPending();

    /**
     * Count pending dead letters
     */
    @Select("SELECT COUNT(*) FROM dead_letter_record WHERE status = 'PENDING'")
    Long countPending();

    /**
     * Find by original queue
     */
    @Select("SELECT * FROM dead_letter_record WHERE original_queue = #{queue} AND status = 'PENDING'")
    List<DeadLetterRecord> findByOriginalQueue(String queue);
}
