/**
 * WebSocket Service
 * 用于接收后端实时推送通知
 */

import { notification } from 'antd';

// 通知消息类型
export interface NotificationMessage {
  notificationId: string;
  userId?: number;
  title: string;
  content: string;
  type: string;
  level: 'INFO' | 'SUCCESS' | 'WARNING' | 'ERROR';
  data?: Record<string, any>;
  createdAt?: string;
}

// WebSocket 消息类型
interface WSMessage {
  type: 'notification' | 'broadcast' | 'heartbeat' | 'connected';
  data?: NotificationMessage;
  timestamp: number;
}

// 消息处理回调
type MessageHandler = (message: NotificationMessage) => void;

class WebSocketService {
  private ws: WebSocket | null = null;
  private url: string = '';
  private token: string = '';
  private reconnectAttempts = 0;
  private maxReconnectAttempts = 5;
  private reconnectDelay = 3000;
  private heartbeatInterval: ReturnType<typeof setInterval> | null = null;
  private messageHandlers: MessageHandler[] = [];
  private isManualClose = false;

  /**
   * 连接 WebSocket
   */
  connect(token: string): void {
    if (this.ws?.readyState === WebSocket.OPEN) {
      console.log('WebSocket 已经连接');
      return;
    }

    this.token = token;
    this.isManualClose = false;
    
    // 构建 WebSocket URL
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = process.env.REACT_APP_WS_HOST || window.location.host;
    this.url = `${protocol}//${host}/ws/notifications?token=${token}`;

    try {
      this.ws = new WebSocket(this.url);
      this.setupEventHandlers();
    } catch (error) {
      console.error('WebSocket 连接失败:', error);
      this.scheduleReconnect();
    }
  }

  /**
   * 设置事件处理器
   */
  private setupEventHandlers(): void {
    if (!this.ws) return;

    // 连接成功
    this.ws.onopen = () => {
      console.log('✅ WebSocket 已连接');
      this.reconnectAttempts = 0;
      this.startHeartbeat();
      
      notification.success({
        message: '实时通知已连接',
        description: '您将收到系统的实时推送消息',
        duration: 2,
      });
    };

    // 收到消息
    this.ws.onmessage = (event: MessageEvent) => {
      try {
        const message: WSMessage = JSON.parse(event.data);
        this.handleMessage(message);
      } catch (error) {
        console.error('解析 WebSocket 消息失败:', error);
      }
    };

    // 连接关闭
    this.ws.onclose = (event: CloseEvent) => {
      console.log('❌ WebSocket 已断开:', event.code, event.reason);
      this.stopHeartbeat();
      
      if (!this.isManualClose) {
        this.scheduleReconnect();
      }
    };

    // 连接错误
    this.ws.onerror = (error: Event) => {
      console.error('WebSocket 错误:', error);
    };
  }

  /**
   * 处理收到的消息
   */
  private handleMessage(message: WSMessage): void {
    console.log('📨 收到 WebSocket 消息:', message);

    switch (message.type) {
      case 'notification':
      case 'broadcast':
        if (message.data) {
          this.showNotification(message.data);
          // 调用所有注册的处理器
          this.messageHandlers.forEach(handler => handler(message.data!));
        }
        break;
      case 'connected':
        console.log('WebSocket 连接确认');
        break;
      case 'heartbeat':
        // 心跳响应，无需处理
        break;
      default:
        console.log('未知消息类型:', message.type);
    }
  }

  /**
   * 显示通知
   */
  private showNotification(msg: NotificationMessage): void {
    const notificationConfig = {
      message: msg.title,
      description: msg.content,
      duration: 4.5,
      onClick: () => {
        // 点击通知时的处理
        if (msg.data?.documentId) {
          window.location.href = `/documents/${msg.data.documentId}`;
        } else if (msg.data?.taskId) {
          window.location.href = `/tasks/${msg.data.taskId}`;
        }
      },
    };

    // 根据级别显示不同类型的通知
    switch (msg.level) {
      case 'SUCCESS':
        notification.success(notificationConfig);
        break;
      case 'WARNING':
        notification.warning(notificationConfig);
        break;
      case 'ERROR':
        notification.error(notificationConfig);
        break;
      case 'INFO':
      default:
        notification.info(notificationConfig);
        break;
    }
  }

  /**
   * 发送心跳
   */
  private startHeartbeat(): void {
    this.stopHeartbeat();
    this.heartbeatInterval = setInterval(() => {
      this.sendMessage({ type: 'heartbeat', timestamp: Date.now() });
    }, 30000); // 每 30 秒
  }

  /**
   * 停止心跳
   */
  private stopHeartbeat(): void {
    if (this.heartbeatInterval) {
      clearInterval(this.heartbeatInterval);
      this.heartbeatInterval = null;
    }
  }

  /**
   * 发送消息
   */
  sendMessage(data: any): void {
    if (this.ws?.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(data));
    }
  }

  /**
   * 计划重连
   */
  private scheduleReconnect(): void {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.log('❌ WebSocket 重连次数已达上限');
      notification.error({
        message: '连接断开',
        description: '实时通知连接已断开，请刷新页面重试',
        duration: 0,
      });
      return;
    }

    this.reconnectAttempts++;
    console.log(`🔄 ${this.reconnectDelay / 1000}秒后尝试重连... (${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
    
    setTimeout(() => {
      if (this.token) {
        this.connect(this.token);
      }
    }, this.reconnectDelay);
  }

  /**
   * 注册消息处理器
   */
  onMessage(handler: MessageHandler): () => void {
    this.messageHandlers.push(handler);
    // 返回取消注册的函数
    return () => {
      const index = this.messageHandlers.indexOf(handler);
      if (index > -1) {
        this.messageHandlers.splice(index, 1);
      }
    };
  }

  /**
   * 断开连接
   */
  disconnect(): void {
    this.isManualClose = true;
    this.stopHeartbeat();
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
    console.log('WebSocket 已手动断开');
  }

  /**
   * 获取连接状态
   */
  isConnected(): boolean {
    return this.ws?.readyState === WebSocket.OPEN;
  }

  /**
   * 获取连接状态文本
   */
  getStatus(): string {
    if (!this.ws) return '未连接';
    switch (this.ws.readyState) {
      case WebSocket.CONNECTING:
        return '连接中...';
      case WebSocket.OPEN:
        return '已连接';
      case WebSocket.CLOSING:
        return '关闭中...';
      case WebSocket.CLOSED:
        return '已断开';
      default:
        return '未知';
    }
  }
}

// 导出单例
export const wsService = new WebSocketService();

export default wsService;
