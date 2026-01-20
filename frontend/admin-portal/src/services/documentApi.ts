import request from './request'
import type { Document, PageResult } from '@/types'

export interface DocumentQuery {
  pageNum?: number
  pageSize?: number
  title?: string
  fileType?: string
  vectorStatus?: string
}

export const documentApi = {
  /**
   * Get document list
   */
  getDocuments: (params: DocumentQuery): Promise<PageResult<Document>> => {
    return request.get('/documents', { params })
  },

  /**
   * Get document by ID
   */
  getDocumentById: (id: number): Promise<Document> => {
    return request.get(`/documents/${id}`)
  },

  /**
   * Upload document
   */
  uploadDocument: (formData: FormData): Promise<Document> => {
    return request.post('/documents/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
  },

  /**
   * Update document
   */
  updateDocument: (id: number, data: Partial<Document>): Promise<Document> => {
    return request.put(`/documents/${id}`, data)
  },

  /**
   * Delete document
   */
  deleteDocument: (id: number): Promise<void> => {
    return request.delete(`/documents/${id}`)
  },

  /**
   * Batch delete documents
   */
  batchDeleteDocuments: (ids: number[]): Promise<void> => {
    return request.post('/documents/batch-delete', { ids })
  },

  /**
   * Re-vectorize document
   */
  reVectorize: (id: number): Promise<void> => {
    return request.post(`/documents/${id}/vectorize`)
  },

  /**
   * Get document download URL
   */
  getDownloadUrl: (id: number): Promise<{ url: string }> => {
    return request.get(`/documents/${id}/download`)
  },

  /**
   * Get document statistics
   */
  getStatistics: (): Promise<{
    total: number
    byType: Record<string, number>
    byStatus: Record<string, number>
  }> => {
    return request.get('/documents/statistics')
  },
}
