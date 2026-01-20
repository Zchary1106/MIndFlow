package com.enterprise.scheduler.domain.dto;

import lombok.Data;
import java.util.Map;

/**
 * Quick Action DTO
 */
@Data
public class QuickActionDTO {
    
    /**
     * Action key identifier
     * Options: daily_report, weekly_report, doc_summary, quality_check, cache_refresh, vectorize_docs
     */
    private String actionKey;
    
    /**
     * Additional parameters for the action
     */
    private Map<String, Object> params;
}
