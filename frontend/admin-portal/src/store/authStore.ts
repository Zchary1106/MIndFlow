import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import wsService from '@/services/websocket'
import type { User } from '@/types'

// 是否为开发模式
const isDev = import.meta.env.DEV;

interface AuthState {
  token: string | null
  user: User | null
  isAuthenticated: boolean
  
  // Actions
  setToken: (token: string) => void
  setUser: (user: User) => void
  login: (token: string, user: User) => void
  logout: () => void
  updateUser: (user: Partial<User>) => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      user: null,
      isAuthenticated: false,

      setToken: (token) => 
        set({ token, isAuthenticated: !!token }),

      setUser: (user) => 
        set({ user }),

      login: (token, user) => {
        // 开发模式且是 mock token 时，跳过 WebSocket 连接
        const isDevToken = token.startsWith('dev-token-');
        if (!isDevToken) {
          wsService.connect(token)
        } else if (isDev) {
          console.log('🔧 [DEV] 跳过 WebSocket 连接（演示模式）');
        }
        set({ token, user, isAuthenticated: true })
      },

      logout: () => {
        // 登出时断开 WebSocket
        wsService.disconnect()
        set({ token: null, user: null, isAuthenticated: false })
      },

      updateUser: (userData) =>
        set((state) => ({
          user: state.user ? { ...state.user, ...userData } : null,
        })),
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({
        token: state.token,
        user: state.user,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
)
