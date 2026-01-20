package com.enterprise.scheduler.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Report VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportVO {
    
    /**
     * Report type: DAILY, WEEKLY, MONTHLY
     */
    private String reportType;
    
    /**
     * Report title
     */
    private String title;
    
    /**
     * Report content (formatted text)
     */
    private String content;
    
    /**
     * Generation time
     */
    private LocalDateTime generatedAt;
    
    /**
     * Report metrics data
     */
    private Map<String, Object> metrics;
    
    /**
     * AI insights (if enabled)
     */
    private String aiInsights;
    
    /**
     * Report period start date
     */
    private String periodStart;
    
    /**
     * Report period end date
     */
    private String periodEnd;
}
