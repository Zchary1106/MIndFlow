import request from './request'
import type { QARequest, QAResponse, QAHistory, PageResult } from '@/types'

export interface QAHistoryQuery {
  pageNum?: number
  pageSize?: number
  startDate?: string
  endDate?: string
}

export interface StreamCallbacks {
  onMessage: (content: string) => void
  onDone: () => void
  onError: (error: string) => void
}

export const qaApi = {
  /**
   * Ask a question
   */
  ask: (data: QARequest): Promise<QAResponse> => {
    return request.post('/qa/ask', data)
  },

  /**
   * Ask a question with streaming response
   */
  askStream: async (
    data: QARequest & { context?: string },
    callbacks: StreamCallbacks
  ): Promise<void> => {
    const baseUrl = import.meta.env.VITE_LLM_API_URL || 'http://localhost:8002'
    
    try {
      const response = await fetch(`${baseUrl}/api/generate/stream`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          question: data.question,
          context: data.context || '',
          model: data.model || 'claude',
          max_tokens: 2000,
          temperature: 0.7,
        }),
      })

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`)
      }

      const reader = response.body?.getReader()
      const decoder = new TextDecoder()

      if (!reader) {
        throw new Error('No response body')
      }

      while (true) {
        const { done, value } = await reader.read()
        
        if (done) {
          callbacks.onDone()
          break
        }

        const chunk = decoder.decode(value)
        const lines = chunk.split('\n')

        for (const line of lines) {
          if (line.startsWith('data: ')) {
            try {
              const jsonStr = line.slice(6)
              const data = JSON.parse(jsonStr)
              
              if (data.error) {
                callbacks.onError(data.error)
                return
              }
              
              if (data.content) {
                callbacks.onMessage(data.content)
              }
              
              if (data.done) {
                callbacks.onDone()
                return
              }
            } catch (e) {
              // Skip invalid JSON
            }
          }
        }
      }
    } catch (error) {
      callbacks.onError(error instanceof Error ? error.message : 'Stream failed')
    }
  },

  /**
   * Get Q&A history
   */
  getHistory: (params: QAHistoryQuery): Promise<PageResult<QAHistory>> => {
    return request.get('/qa/history', { params })
  },

  /**
   * Get Q&A by ID
   */
  getById: (id: number): Promise<QAHistory> => {
    return request.get(`/qa/history/${id}`)
  },

  /**
   * Rate a Q&A
   */
  rate: (id: number, rating: number, feedback?: string): Promise<void> => {
    return request.post(`/qa/history/${id}/rate`, { rating, feedback })
  },

  /**
   * Delete Q&A history
   */
  deleteHistory: (id: number): Promise<void> => {
    return request.delete(`/qa/history/${id}`)
  },

  /**
   * Get Q&A statistics
   */
  getStatistics: (): Promise<{
    total: number
    todayCount: number
    avgResponseTime: number
    avgRating: number
  }> => {
    return request.get('/qa/statistics')
  },
}
