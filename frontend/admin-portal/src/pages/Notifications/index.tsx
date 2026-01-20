import React, { useState } from 'react';
import {
  Card,
  List,
  Badge,
  Button,
  Tabs,
  Empty,
  Avatar,
  Typography,
  Space,
  Tag,
  Popconfirm,
  message,
  Dropdown,
  Spin,
} from 'antd';
import {
  BellOutlined,
  CheckOutlined,
  DeleteOutlined,
  SettingOutlined,
  InfoCircleOutlined,
  WarningOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  ClockCircleOutlined,
  MessageOutlined,
  FileTextOutlined,
  RobotOutlined,
  MoreOutlined,
  ClearOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import type { TabsProps, MenuProps } from 'antd';

const { Text, Paragraph } = Typography;

// 通知类型
interface Notification {
  id: string;
  type: 'info' | 'success' | 'warning' | 'error';
  category: 'system' | 'task' | 'document' | 'agent' | 'message';
  title: string;
  content: string;
  time: string;
  read: boolean;
  actionUrl?: string;
}

// 模拟通知数据
const mockNotifications: Notification[] = [
  {
    id: '1',
    type: 'success',
    category: 'task',
    title: '定时任务执行成功',
    content: '文档摘要生成任务已完成，共处理 15 个文档',
    time: '5 分钟前',
    read: false,
  },
  {
    id: '2',
    type: 'info',
    category: 'document',
    title: '新文档上传',
    content: '用户 admin 上传了新文档 "技术规范v2.0.pdf"',
    time: '30 分钟前',
    read: false,
  },
  {
    id: '3',
    type: 'warning',
    category: 'system',
    title: '存储空间预警',
    content: '系统存储空间使用率已达 85%，建议及时清理',
    time: '1 小时前',
    read: false,
  },
  {
    id: '4',
    type: 'info',
    category: 'agent',
    title: 'Agent 任务完成',
    content: 'QA Agent 完成了一次知识库问答任务',
    time: '2 小时前',
    read: true,
  },
  {
    id: '5',
    type: 'error',
    category: 'task',
    title: '任务执行失败',
    content: '数据同步任务执行失败，请检查数据库连接',
    time: '3 小时前',
    read: true,
  },
  {
    id: '6',
    type: 'success',
    category: 'system',
    title: '系统更新完成',
    content: '系统已更新到最新版本 v1.2.0',
    time: '1 天前',
    read: true,
  },
  {
    id: '7',
    type: 'info',
    category: 'message',
    title: '新消息提醒',
    content: '您有一条来自管理员的新消息',
    time: '2 天前',
    read: true,
  },
];

const Notifications: React.FC = () => {
  const [notifications, setNotifications] = useState<Notification[]>(mockNotifications);
  const [loading, setLoading] = useState(false);
  const [activeTab, setActiveTab] = useState('all');

  // 获取类型图标
  const getTypeIcon = (type: string) => {
    switch (type) {
      case 'success':
        return <CheckCircleOutlined style={{ color: '#52c41a' }} />;
      case 'warning':
        return <WarningOutlined style={{ color: '#faad14' }} />;
      case 'error':
        return <CloseCircleOutlined style={{ color: '#ff4d4f' }} />;
      default:
        return <InfoCircleOutlined style={{ color: '#1890ff' }} />;
    }
  };

  // 获取分类图标
  const getCategoryIcon = (category: string) => {
    switch (category) {
      case 'task':
        return <ClockCircleOutlined />;
      case 'document':
        return <FileTextOutlined />;
      case 'agent':
        return <RobotOutlined />;
      case 'message':
        return <MessageOutlined />;
      default:
        return <SettingOutlined />;
    }
  };

  // 获取分类颜色
  const getCategoryColor = (category: string) => {
    switch (category) {
      case 'task':
        return 'blue';
      case 'document':
        return 'green';
      case 'agent':
        return 'purple';
      case 'message':
        return 'cyan';
      default:
        return 'default';
    }
  };

  // 获取分类名称
  const getCategoryName = (category: string) => {
    switch (category) {
      case 'task':
        return '任务';
      case 'document':
        return '文档';
      case 'agent':
        return 'Agent';
      case 'message':
        return '消息';
      default:
        return '系统';
    }
  };

  // 标记为已读
  const markAsRead = (id: string) => {
    setNotifications(
      notifications.map((n) => (n.id === id ? { ...n, read: true } : n))
    );
  };

  // 标记全部已读
  const markAllAsRead = () => {
    setNotifications(notifications.map((n) => ({ ...n, read: true })));
    message.success('已全部标记为已读');
  };

  // 删除通知
  const deleteNotification = (id: string) => {
    setNotifications(notifications.filter((n) => n.id !== id));
    message.success('已删除');
  };

  // 清空已读通知
  const clearReadNotifications = () => {
    setNotifications(notifications.filter((n) => !n.read));
    message.success('已清空已读通知');
  };

  // 刷新通知
  const refreshNotifications = () => {
    setLoading(true);
    setTimeout(() => {
      setLoading(false);
      message.success('已刷新');
    }, 1000);
  };

  // 过滤通知
  const filteredNotifications = notifications.filter((n) => {
    if (activeTab === 'all') return true;
    if (activeTab === 'unread') return !n.read;
    return n.category === activeTab;
  });

  // 未读数量
  const unreadCount = notifications.filter((n) => !n.read).length;

  // 操作菜单
  const getItemActions = (item: Notification): MenuProps['items'] => [
    {
      key: 'read',
      icon: <CheckOutlined />,
      label: item.read ? '已读' : '标记为已读',
      disabled: item.read,
      onClick: () => markAsRead(item.id),
    },
    {
      key: 'delete',
      icon: <DeleteOutlined />,
      label: '删除',
      danger: true,
      onClick: () => deleteNotification(item.id),
    },
  ];

  // Tab 项
  const tabItems: TabsProps['items'] = [
    {
      key: 'all',
      label: (
        <span>
          全部
          <Badge count={notifications.length} size="small" className="ml-2" />
        </span>
      ),
    },
    {
      key: 'unread',
      label: (
        <span>
          未读
          <Badge count={unreadCount} size="small" className="ml-2" />
        </span>
      ),
    },
    {
      key: 'system',
      label: '系统',
    },
    {
      key: 'task',
      label: '任务',
    },
    {
      key: 'document',
      label: '文档',
    },
    {
      key: 'agent',
      label: 'Agent',
    },
  ];

  return (
    <div className="p-6">
      <Card
        title={
          <Space>
            <BellOutlined />
            消息通知
            {unreadCount > 0 && <Badge count={unreadCount} />}
          </Space>
        }
        extra={
          <Space>
            <Button icon={<ReloadOutlined />} onClick={refreshNotifications}>
              刷新
            </Button>
            <Button icon={<CheckOutlined />} onClick={markAllAsRead}>
              全部已读
            </Button>
            <Popconfirm
              title="确定清空所有已读通知吗？"
              onConfirm={clearReadNotifications}
            >
              <Button icon={<ClearOutlined />} danger>
                清空已读
              </Button>
            </Popconfirm>
          </Space>
        }
      >
        <Tabs
          activeKey={activeTab}
          onChange={setActiveTab}
          items={tabItems}
          className="mb-4"
        />

        <Spin spinning={loading}>
          {filteredNotifications.length === 0 ? (
            <Empty description="暂无通知" />
          ) : (
            <List
              itemLayout="horizontal"
              dataSource={filteredNotifications}
              renderItem={(item) => (
                <List.Item
                  className={`cursor-pointer hover:bg-gray-50 rounded-lg px-4 ${
                    !item.read ? 'bg-blue-50' : ''
                  }`}
                  onClick={() => !item.read && markAsRead(item.id)}
                  actions={[
                    <Dropdown
                      key="more"
                      menu={{ items: getItemActions(item) }}
                      trigger={['click']}
                    >
                      <Button type="text" icon={<MoreOutlined />} />
                    </Dropdown>,
                  ]}
                >
                  <List.Item.Meta
                    avatar={
                      <Badge dot={!item.read}>
                        <Avatar
                          icon={getCategoryIcon(item.category)}
                          style={{
                            backgroundColor:
                              item.type === 'error'
                                ? '#fff1f0'
                                : item.type === 'warning'
                                ? '#fffbe6'
                                : item.type === 'success'
                                ? '#f6ffed'
                                : '#e6f7ff',
                            color:
                              item.type === 'error'
                                ? '#ff4d4f'
                                : item.type === 'warning'
                                ? '#faad14'
                                : item.type === 'success'
                                ? '#52c41a'
                                : '#1890ff',
                          }}
                        />
                      </Badge>
                    }
                    title={
                      <Space>
                        {getTypeIcon(item.type)}
                        <Text strong={!item.read}>{item.title}</Text>
                        <Tag color={getCategoryColor(item.category)}>
                          {getCategoryName(item.category)}
                        </Tag>
                      </Space>
                    }
                    description={
                      <div>
                        <Paragraph
                          className="mb-1"
                          ellipsis={{ rows: 2 }}
                          type={item.read ? 'secondary' : undefined}
                        >
                          {item.content}
                        </Paragraph>
                        <Text type="secondary" className="text-xs">
                          {item.time}
                        </Text>
                      </div>
                    }
                  />
                </List.Item>
              )}
            />
          )}
        </Spin>
      </Card>
    </div>
  );
};

export default Notifications;
