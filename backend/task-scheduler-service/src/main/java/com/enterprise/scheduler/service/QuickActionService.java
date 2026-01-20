package com.enterprise.scheduler.service;

import com.enterprise.scheduler.domain.vo.ReportVO;
import java.util.Map;

/**
 * Quick Action Service Interface
 * Provides one-click operations for common tasks
 */
public interface QuickActionService {

    /**
     * Execute a quick action by key
     * @param actionKey Action identifier
     * @param params Additional parameters
     * @return Execution result
     */
    Map<String, Object> executeAction(String actionKey, Map<String, Object> params);

    /**
     * Generate a data report
     * @param reportType DAILY, WEEKLY, or MONTHLY
     * @return Generated report
     */
    ReportVO generateReport(String reportType);

    /**
     * Get the latest cached report
     * @param reportType DAILY, WEEKLY, or MONTHLY
     * @return Latest report or null if not found
     */
    ReportVO getLatestReport(String reportType);

    /**
     * Trigger document summary generation
     * @param batchSize Number of documents to process
     * @return Execution result
     */
    Map<String, Object> triggerDocSummary(int batchSize);

    /**
     * Trigger knowledge base quality check
     * @return Execution result
     */
    Map<String, Object> triggerQualityCheck();

    /**
     * Trigger cache refresh
     * @param keyPattern Redis key pattern to refresh
     * @return Execution result
     */
    Map<String, Object> triggerCacheRefresh(String keyPattern);

    /**
     * Trigger document vectorization
     * @param batchSize Number of documents to vectorize
     * @return Execution result
     */
    Map<String, Object> triggerVectorize(int batchSize);

    /**
     * Get system statistics
     * @return Statistics map
     */
    Map<String, Object> getSystemStats();
}
