import axios, { AxiosInstance, InternalAxiosRequestConfig, AxiosResponse, AxiosError } from 'axios'
import { message, notification } from 'antd'
import { useAuthStore } from '@/store/authStore'
import { isTokenExpiringSoon, refreshToken } from './tokenService'
import type { ApiResponse } from '@/types'

// ==================== 开发模式配置 ====================

// 开发模式下，后端不可用时允许继续使用（Mock 模式）
const isDev = import.meta.env.DEV;
const SKIP_AUTH_IN_DEV = true; // 开发模式下跳过认证失败的强制跳转
const DEV_TIMEOUT = 3000; // 开发模式下的超时时间（3秒快速失败）
const PROD_TIMEOUT = 30000; // 生产模式下的超时时间

// ==================== 配置 ====================

interface RetryConfig {
  maxRetries: number;        // 最大重试次数
  retryDelay: number;        // 重试延迟(ms)
  retryableStatuses: number[]; // 可重试的状态码
}

const RETRY_CONFIG: RetryConfig = {
  maxRetries: 3,
  retryDelay: 1000,
  retryableStatuses: [408, 500, 502, 503, 504], // 超时和服务器错误可重试
}

// 扩展 AxiosRequestConfig 以支持重试和 Token 刷新
declare module 'axios' {
  interface InternalAxiosRequestConfig {
    _retryCount?: number;
    _skipRetry?: boolean;
    _skipTokenRefresh?: boolean;
    _isRetryAfterRefresh?: boolean;
  }
}

// ==================== 工具函数 ====================

/**
 * 延迟函数
 */
const delay = (ms: number): Promise<void> => 
  new Promise(resolve => setTimeout(resolve, ms));

/**
 * 指数退避延迟
 */
const getRetryDelay = (retryCount: number, baseDelay: number): number => {
  return baseDelay * Math.pow(2, retryCount - 1) + Math.random() * 100;
};

/**
 * 判断是否应该重试
 */
const shouldRetry = (error: AxiosError, config: InternalAxiosRequestConfig): boolean => {
  // 如果标记跳过重试，则不重试
  if (config._skipRetry) return false;
  
  // 如果已达到最大重试次数，则不重试
  const retryCount = config._retryCount || 0;
  if (retryCount >= RETRY_CONFIG.maxRetries) return false;
  
  // 网络错误（无响应）可重试
  if (!error.response) return true;
  
  // 检查状态码是否在可重试列表中
  return RETRY_CONFIG.retryableStatuses.includes(error.response.status);
};

// ==================== 429 限流处理 ====================

let rateLimitNotificationShown = false;

/**
 * 处理 429 限流响应
 */
const handleRateLimit = (error: AxiosError): void => {
  const retryAfter = error.response?.headers?.['retry-after'];
  const retrySeconds = retryAfter ? parseInt(retryAfter, 10) : 60;
  
  // 避免重复显示通知
  if (!rateLimitNotificationShown) {
    rateLimitNotificationShown = true;
    
    notification.warning({
      message: '请求过于频繁',
      description: `请在 ${retrySeconds} 秒后重试。频繁请求可能会被暂时限制访问。`,
      duration: retrySeconds > 10 ? 10 : retrySeconds,
      onClose: () => {
        rateLimitNotificationShown = false;
      },
    });
    
    // 自动重置标志
    setTimeout(() => {
      rateLimitNotificationShown = false;
    }, retrySeconds * 1000);
  }
};

// ==================== Axios 实例 ====================

// Create axios instance
const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: isDev ? DEV_TIMEOUT : PROD_TIMEOUT,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor
request.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    const { token } = useAuthStore.getState()
    
    // Token 即将过期时，先刷新再发送请求
    if (token && !config._skipTokenRefresh && !config.url?.includes('/auth/')) {
      if (isTokenExpiringSoon(token)) {
        console.log('🔄 Token 即将过期，请求前刷新...');
        await refreshToken();
      }
    }
    
    // 获取最新的 token（可能已刷新）
    const currentToken = useAuthStore.getState().token;
    if (currentToken && config.headers) {
      config.headers.Authorization = `Bearer ${currentToken}`
    }
    
    // 初始化重试计数
    if (config._retryCount === undefined) {
      config._retryCount = 0;
    }
    
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Response interceptor
request.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    const { code, msg, data } = response.data
    
    if (code === 200) {
      return data as AxiosResponse
    }
    
    // Business error
    message.error(msg || '请求失败')
    return Promise.reject(new Error(msg || '请求失败'))
  },
  async (error: AxiosError) => {
    const config = error.config as InternalAxiosRequestConfig;
    
    // 处理 429 限流
    if (error.response?.status === 429) {
      handleRateLimit(error);
      return Promise.reject(error);
    }
    
    // 处理 401 - 尝试刷新 Token 后重试
    if (error.response?.status === 401 && config && !config._isRetryAfterRefresh) {
      // 排除登录相关接口
      if (!config.url?.includes('/auth/login') && !config.url?.includes('/auth/refresh')) {
        console.log('🔄 收到 401，尝试刷新 Token...');
        const newToken = await refreshToken();
        
        if (newToken) {
          // 使用新 Token 重试原请求
          config._isRetryAfterRefresh = true;
          config.headers = config.headers || {};
          config.headers.Authorization = `Bearer ${newToken}`;
          return request(config);
        }
      }
      
      // 开发模式下，跳过强制登出，只打印警告
      if (isDev && SKIP_AUTH_IN_DEV) {
        console.warn('⚠️ [DEV] 认证失败，但开发模式下跳过强制登出');
        return Promise.reject(error);
      }
      
      // Token 刷新失败或是登录接口，正常处理 401
      message.error('登录已过期，请重新登录');
      useAuthStore.getState().logout();
      window.location.href = '/login';
      return Promise.reject(error);
    }
    
    // 处理重试逻辑
    if (config && shouldRetry(error, config)) {
      config._retryCount = (config._retryCount || 0) + 1;
      
      const retryDelay = getRetryDelay(config._retryCount, RETRY_CONFIG.retryDelay);
      console.log(`请求失败，${retryDelay}ms 后进行第 ${config._retryCount} 次重试...`);
      
      await delay(retryDelay);
      return request(config);
    }
    
    // 错误处理
    if (error.response) {
      const { status, data } = error.response as AxiosResponse;
      
      switch (status) {
        case 403:
          message.error('没有权限访问该资源')
          break
        case 404:
          message.error('请求的资源不存在')
          break
        case 500:
          message.error('服务器错误，请稍后重试')
          break
        default:
          message.error((data as ApiResponse)?.msg || '请求失败')
      }
    } else if (error.request) {
      message.error('网络错误，请检查网络连接')
    } else {
      message.error('请求配置错误')
    }
    
    return Promise.reject(error)
  }
)

export default request
