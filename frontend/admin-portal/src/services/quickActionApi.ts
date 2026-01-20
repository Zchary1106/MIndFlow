import request from './request'

export interface ReportVO {
  reportType: string
  title: string
  content: string
  generatedAt: string
  metrics: Record<string, any>
  aiInsights: string
  periodStart: string
  periodEnd: string
}

export interface QuickActionResult {
  success: boolean
  message: string
  [key: string]: any
}

export interface SystemStats {
  totalDocuments: number
  activeDocuments: number
  documentTypes: Array<{ type: string; count: number }>
  totalQARecords: number
  todayQARecords: number
  totalTasks: number
  activeTasks: number
  recentTaskStats: Array<{ status: string; count: number }>
  generatedAt: string
}

export const quickActionApi = {
  /**
   * Execute a quick action
   */
  executeAction: (actionKey: string, params?: Record<string, any>): Promise<QuickActionResult> => {
    return request.post('/api/quick-actions/execute', { actionKey, params })
  },

  /**
   * Generate a data report
   */
  generateReport: (reportType: 'DAILY' | 'WEEKLY' | 'MONTHLY'): Promise<ReportVO> => {
    return request.post(`/api/quick-actions/report/generate?reportType=${reportType}`)
  },

  /**
   * Get the latest cached report
   */
  getLatestReport: (reportType: 'DAILY' | 'WEEKLY' | 'MONTHLY'): Promise<ReportVO> => {
    return request.get(`/api/quick-actions/report/latest?reportType=${reportType}`)
  },

  /**
   * Trigger document summary generation
   */
  triggerDocSummary: (batchSize: number = 10): Promise<QuickActionResult> => {
    return request.post(`/api/quick-actions/trigger/doc-summary?batchSize=${batchSize}`)
  },

  /**
   * Trigger knowledge base quality check
   */
  triggerQualityCheck: (): Promise<QuickActionResult> => {
    return request.post('/api/quick-actions/trigger/quality-check')
  },

  /**
   * Trigger cache refresh
   */
  triggerCacheRefresh: (keyPattern: string = '*'): Promise<QuickActionResult> => {
    return request.post(`/api/quick-actions/trigger/cache-refresh?keyPattern=${encodeURIComponent(keyPattern)}`)
  },

  /**
   * Trigger document vectorization
   */
  triggerVectorize: (batchSize: number = 20): Promise<QuickActionResult> => {
    return request.post(`/api/quick-actions/trigger/vectorize?batchSize=${batchSize}`)
  },

  /**
   * Get system statistics
   */
  getSystemStats: (): Promise<SystemStats> => {
    return request.get('/api/quick-actions/stats')
  },
}
