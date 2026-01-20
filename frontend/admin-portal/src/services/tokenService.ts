/**
 * Token 刷新服务
 * 
 * 实现无感刷新 Token：
 * 1. 在 Token 即将过期时自动刷新
 * 2. 当请求返回 401 时尝试刷新后重试
 * 3. 多个请求同时触发刷新时，只执行一次刷新
 */

import axios, { AxiosRequestConfig } from 'axios';
import { useAuthStore } from '@/store/authStore';

// Token 刷新状态
let isRefreshing = false;
let refreshSubscribers: ((token: string) => void)[] = [];

// 配置
const TOKEN_REFRESH_THRESHOLD = 5 * 60 * 1000; // Token 过期前 5 分钟刷新
const BASE_URL = '/api';

/**
 * 解析 JWT Token 获取过期时间
 */
export const parseJwtExpiration = (token: string): number | null => {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    
    const payload = JSON.parse(atob(parts[1]));
    return payload.exp ? payload.exp * 1000 : null; // 转换为毫秒
  } catch {
    return null;
  }
};

/**
 * 检查 Token 是否即将过期
 */
export const isTokenExpiringSoon = (token: string): boolean => {
  const expTime = parseJwtExpiration(token);
  if (!expTime) return false;
  
  return expTime - Date.now() < TOKEN_REFRESH_THRESHOLD;
};

/**
 * 检查 Token 是否已过期
 */
export const isTokenExpired = (token: string): boolean => {
  const expTime = parseJwtExpiration(token);
  if (!expTime) return true;
  
  return Date.now() >= expTime;
};

/**
 * 订阅 Token 刷新完成
 */
const subscribeTokenRefresh = (callback: (token: string) => void): void => {
  refreshSubscribers.push(callback);
};

/**
 * 通知所有订阅者 Token 已刷新
 */
const onTokenRefreshed = (token: string): void => {
  refreshSubscribers.forEach(callback => callback(token));
  refreshSubscribers = [];
};

/**
 * 通知所有订阅者刷新失败
 */
const onRefreshFailed = (): void => {
  refreshSubscribers = [];
};

/**
 * 刷新 Token
 */
export const refreshToken = async (): Promise<string | null> => {
  const { token: currentToken, setToken, logout } = useAuthStore.getState();
  
  if (!currentToken) {
    return null;
  }
  
  // 如果正在刷新，等待刷新完成
  if (isRefreshing) {
    return new Promise<string>((resolve) => {
      subscribeTokenRefresh(resolve);
    });
  }
  
  isRefreshing = true;
  
  try {
    // 使用独立的 axios 实例，避免触发拦截器
    const response = await axios.post(
      `${BASE_URL}/auth/refresh`,
      {},
      {
        headers: {
          Authorization: `Bearer ${currentToken}`,
        },
      }
    );
    
    const newToken = response.data?.data?.token || response.data?.token;
    
    if (newToken) {
      setToken(newToken);
      onTokenRefreshed(newToken);
      console.log('✅ Token 刷新成功');
      return newToken;
    } else {
      throw new Error('刷新响应中没有 token');
    }
  } catch (error) {
    console.error('❌ Token 刷新失败:', error);
    onRefreshFailed();
    
    // 刷新失败，登出用户
    logout();
    window.location.href = '/login';
    
    return null;
  } finally {
    isRefreshing = false;
  }
};

/**
 * 带 Token 刷新的请求重试
 */
export const retryRequestWithNewToken = async (
  config: AxiosRequestConfig
): Promise<any> => {
  const newToken = await refreshToken();
  
  if (!newToken) {
    return Promise.reject(new Error('Token 刷新失败'));
  }
  
  // 使用新 Token 重试请求
  const newConfig = {
    ...config,
    headers: {
      ...config.headers,
      Authorization: `Bearer ${newToken}`,
    },
  };
  
  return axios(newConfig);
};

/**
 * 启动 Token 自动刷新检查
 * 在应用启动时调用
 */
export const startTokenRefreshChecker = (): (() => void) => {
  const CHECK_INTERVAL = 60 * 1000; // 每分钟检查一次
  
  const checkAndRefresh = async () => {
    const { token, isAuthenticated } = useAuthStore.getState();
    
    if (!isAuthenticated || !token) return;
    
    if (isTokenExpiringSoon(token)) {
      console.log('🔄 Token 即将过期，自动刷新...');
      await refreshToken();
    }
  };
  
  // 立即检查一次
  checkAndRefresh();
  
  // 定时检查
  const intervalId = setInterval(checkAndRefresh, CHECK_INTERVAL);
  
  // 返回清理函数
  return () => clearInterval(intervalId);
};

export default {
  parseJwtExpiration,
  isTokenExpiringSoon,
  isTokenExpired,
  refreshToken,
  retryRequestWithNewToken,
  startTokenRefreshChecker,
};
