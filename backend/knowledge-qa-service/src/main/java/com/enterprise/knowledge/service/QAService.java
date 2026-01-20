package com.enterprise.knowledge.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.entity.QAHistory;
import com.enterprise.knowledge.domain.vo.QAResponseVO;

/**
 * QA Service
 */
public interface QAService {

    /**
     * Ask question and get AI answer
     */
    QAResponseVO ask(QARequestDTO request);

    /**
     * Get QA history for user
     */
    Page<QAHistory> getHistory(Long userId, int page, int size);

    /**
     * Rate QA
     */
    void rateQA(Long qaId, Integer rating, String feedback);
}
