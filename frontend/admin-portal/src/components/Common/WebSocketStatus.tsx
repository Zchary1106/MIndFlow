/**
 * WebSocket Status Component
 * 显示 WebSocket 连接状态的小组件
 */

import React from 'react';
import { Badge, Tooltip, Space } from 'antd';
import { WifiOutlined, DisconnectOutlined } from '@ant-design/icons';
import { useWebSocket } from '../../hooks/useWebSocket';

interface WebSocketStatusProps {
  showText?: boolean;
}

const WebSocketStatus: React.FC<WebSocketStatusProps> = ({ showText = false }) => {
  const { isConnected, status } = useWebSocket({ autoConnect: false });

  const statusConfig = isConnected
    ? {
        status: 'success' as const,
        icon: <WifiOutlined style={{ color: '#52c41a' }} />,
        text: '实时通知已连接',
        color: '#52c41a',
      }
    : {
        status: 'error' as const,
        icon: <DisconnectOutlined style={{ color: '#ff4d4f' }} />,
        text: '实时通知未连接',
        color: '#ff4d4f',
      };

  return (
    <Tooltip title={`${statusConfig.text} (${status})`}>
      <Space size={4} style={{ cursor: 'pointer' }}>
        <Badge status={statusConfig.status} />
        {statusConfig.icon}
        {showText && (
          <span style={{ fontSize: 12, color: statusConfig.color }}>
            {isConnected ? '已连接' : '未连接'}
          </span>
        )}
      </Space>
    </Tooltip>
  );
};

export default WebSocketStatus;
