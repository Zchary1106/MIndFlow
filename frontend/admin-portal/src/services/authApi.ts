import request from './request'
import type { LoginRequest, LoginResponse, User } from '@/types'

export const authApi = {
  /**
   * User login
   */
  login: (data: LoginRequest): Promise<LoginResponse> => {
    return request.post('/auth/login', data)
  },

  /**
   * User logout
   */
  logout: (): Promise<void> => {
    return request.post('/auth/logout')
  },

  /**
   * Get current user info
   */
  getCurrentUser: (): Promise<User> => {
    return request.get('/auth/me')
  },

  /**
   * Refresh token
   */
  refreshToken: (): Promise<{ token: string }> => {
    return request.post('/auth/refresh')
  },

  /**
   * Change password
   */
  changePassword: (data: { oldPassword: string; newPassword: string }): Promise<void> => {
    return request.post('/auth/change-password', data)
  },
}
