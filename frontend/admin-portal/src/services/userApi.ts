import request from './request'
import type { User } from '@/types'

export interface UpdateProfileRequest {
  nickname?: string
  email?: string
  phone?: string
}

export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
}

export const userApi = {
  /**
   * Get current user profile
   */
  getProfile: (): Promise<User> => {
    return request.get('/user/profile')
  },

  /**
   * Update user profile
   */
  updateProfile: (data: UpdateProfileRequest): Promise<User> => {
    return request.put('/user/profile', data)
  },

  /**
   * Upload user avatar
   */
  uploadAvatar: (file: File): Promise<{ avatarUrl: string }> => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/user/avatar', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
  },

  /**
   * Change password
   */
  changePassword: (data: ChangePasswordRequest): Promise<void> => {
    return request.post('/user/change-password', data)
  },

  /**
   * Get user statistics
   */
  getStatistics: (): Promise<{
    documentsUploaded: number
    questionsAsked: number
    tasksCreated: number
    loginDays: number
  }> => {
    return request.get('/user/statistics')
  },

  /**
   * Get user activity logs
   */
  getActivityLogs: (params?: { page?: number; size?: number }): Promise<{
    content: Array<{
      id: number
      action: string
      description: string
      time: string
      ip?: string
    }>
    totalElements: number
  }> => {
    return request.get('/user/activity-logs', { params })
  },
}
