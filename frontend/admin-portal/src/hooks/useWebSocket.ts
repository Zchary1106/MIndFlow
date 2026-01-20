/**
 * useWebSocket Hook
 * React Hook for WebSocket connection management
 */

import { useEffect, useCallback, useState } from 'react';
import wsService, { NotificationMessage } from '../services/websocket';

interface UseWebSocketOptions {
  autoConnect?: boolean;
  onMessage?: (message: NotificationMessage) => void;
}

interface UseWebSocketReturn {
  isConnected: boolean;
  status: string;
  connect: () => void;
  disconnect: () => void;
  sendMessage: (data: any) => void;
}

export function useWebSocket(options: UseWebSocketOptions = {}): UseWebSocketReturn {
  const { autoConnect = true, onMessage } = options;
  const [isConnected, setIsConnected] = useState(false);
  const [status, setStatus] = useState('未连接');

  // 连接 WebSocket
  const connect = useCallback(() => {
    const token = localStorage.getItem('token');
    if (token) {
      wsService.connect(token);
    } else {
      console.warn('无法连接 WebSocket: 未找到 token');
    }
  }, []);

  // 断开连接
  const disconnect = useCallback(() => {
    wsService.disconnect();
  }, []);

  // 发送消息
  const sendMessage = useCallback((data: any) => {
    wsService.sendMessage(data);
  }, []);

  // 更新连接状态
  const updateStatus = useCallback(() => {
    setIsConnected(wsService.isConnected());
    setStatus(wsService.getStatus());
  }, []);

  useEffect(() => {
    // 自动连接
    if (autoConnect) {
      connect();
    }

    // 注册消息处理器
    let unsubscribe: (() => void) | undefined;
    if (onMessage) {
      unsubscribe = wsService.onMessage(onMessage);
    }

    // 定时更新状态
    const statusInterval = setInterval(updateStatus, 1000);

    // 清理
    return () => {
      if (unsubscribe) {
        unsubscribe();
      }
      clearInterval(statusInterval);
    };
  }, [autoConnect, connect, onMessage, updateStatus]);

  return {
    isConnected,
    status,
    connect,
    disconnect,
    sendMessage,
  };
}

export default useWebSocket;
