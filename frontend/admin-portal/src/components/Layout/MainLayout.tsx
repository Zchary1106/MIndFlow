import { useState, useEffect } from 'react'
import { Outlet, useNavigate, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  Layout,
  Menu,
  Avatar,
  Dropdown,
  Space,
  Typography,
  Badge,
  theme,
  Button,
  Tooltip,
} from 'antd'
import {
  DashboardOutlined,
  FileTextOutlined,
  QuestionCircleOutlined,
  ScheduleOutlined,
  UserOutlined,
  LogoutOutlined,
  SettingOutlined,
  BellOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  RobotOutlined,
  SearchOutlined,
  GlobalOutlined,
  MessageOutlined,
  BookOutlined,
  CheckOutlined,
  ShareAltOutlined,
  EditOutlined,
} from '@ant-design/icons'
import type { MenuProps } from 'antd'
import { useAuthStore } from '@/store/authStore'
import { useThemeStore } from '@/store/themeStore'
import { useLanguageStore, type Language } from '@/store/languageStore'
import { ThemeSelector, ThemeToggleButton, GlobalSearch } from '@/components/Common'
import { useHotkey } from '@/hooks/useHotkey'

const { Header, Sider, Content } = Layout
const { Text } = Typography

const MainLayout = () => {
  const { t } = useTranslation()
  const [collapsed, setCollapsed] = useState(false)
  const [searchOpen, setSearchOpen] = useState(false)
  const navigate = useNavigate()
  const location = useLocation()
  const { user, logout } = useAuthStore()
  const { resolvedMode } = useThemeStore()
  const { language, setLanguage } = useLanguageStore()
  const {
    token: { colorBgContainer, borderRadiusLG, colorBorder },
  } = theme.useToken()

  // 菜单项配置 - 使用 t() 函数
  const menuItems: MenuProps['items'] = [
    {
      key: '/dashboard',
      icon: <DashboardOutlined />,
      label: t('menu.dashboard'),
    },
    {
      key: '/documents',
      icon: <FileTextOutlined />,
      label: t('menu.documents'),
      children: [
        { key: '/documents', label: t('menu.documentList') },
        { key: '/documents/upload', label: t('menu.uploadDocument') },
      ],
    },
    {
      key: '/qa',
      icon: <QuestionCircleOutlined />,
      label: t('menu.qa'),
      children: [
        { key: '/qa', label: t('menu.smartQA') },
        { key: '/qa/history', label: t('menu.qaHistory') },
      ],
    },
    {
      key: '/tasks',
      icon: <ScheduleOutlined />,
      label: t('menu.tasks'),
      children: [
        { key: '/tasks', label: t('menu.taskList') },
        { key: '/tasks/create', label: t('menu.createTask') },
      ],
    },
    {
      key: 'agents-menu',
      icon: <RobotOutlined />,
      label: t('menu.agents'),
      children: [
        { key: '/agents', label: t('menu.agentWorkbench') },
        { key: '/agents/config', label: t('menu.agentConfig') },
        { key: '/workflow', label: t('menu.workflowDesigner') },
      ],
    },
    {
      key: 'tools-menu',
      icon: <EditOutlined />,
      label: t('menu.tools'),
      children: [
        { key: '/knowledge-graph', icon: <ShareAltOutlined />, label: t('menu.knowledgeGraph') },
        { key: '/markdown-editor', icon: <EditOutlined />, label: t('menu.markdownEditor') },
      ],
    },
    {
      type: 'divider',
    },
    {
      key: '/settings',
      icon: <SettingOutlined />,
      label: t('menu.settings'),
    },
  ]

  // 全局搜索快捷键 Ctrl+K
  useHotkey('k', () => setSearchOpen(true), { ctrl: true })

  // Handle menu click
  const handleMenuClick: MenuProps['onClick'] = ({ key }) => {
    navigate(key)
  }

  // User dropdown menu
  const userMenuItems: MenuProps['items'] = [
    {
      key: 'profile',
      icon: <UserOutlined />,
      label: t('header.profile'),
    },
    {
      key: 'settings',
      icon: <SettingOutlined />,
      label: t('menu.settings'),
    },
    {
      type: 'divider',
    },
    {
      key: 'logout',
      icon: <LogoutOutlined />,
      label: t('header.logout'),
      danger: true,
    },
  ]

  const handleUserMenuClick: MenuProps['onClick'] = ({ key }) => {
    if (key === 'logout') {
      logout()
      navigate('/login')
    } else if (key === 'profile') {
      navigate('/profile')
    } else if (key === 'settings') {
      navigate('/settings')
    }
  }

  // Get selected keys for menu
  const getSelectedKeys = () => {
    const path = location.pathname
    // Find exact match or parent path
    if (path === '/dashboard') return ['/dashboard']
    if (path.startsWith('/documents')) return [path]
    if (path.startsWith('/qa')) return [path]
    if (path.startsWith('/tasks')) {
      if (path === '/tasks/create') return ['/tasks/create']
      return ['/tasks']
    }
    if (path === '/profile') return ['/profile']
    if (path === '/settings') return ['/settings']
    return [path]
  }

  // Get open keys for submenu
  const getOpenKeys = () => {
    const path = location.pathname
    if (path.startsWith('/documents')) return ['/documents']
    if (path.startsWith('/qa')) return ['/qa']
    if (path.startsWith('/tasks')) return ['/tasks']
    return []
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      {/* Sidebar */}
      <Sider
        trigger={null}
        collapsible
        collapsed={collapsed}
        theme={resolvedMode === 'dark' ? 'dark' : 'light'}
        width={220}
        style={{
          overflow: 'auto',
          height: '100vh',
          position: 'fixed',
          left: 0,
          top: 0,
          bottom: 0,
          borderRight: `1px solid ${colorBorder}`,
          background: colorBgContainer,
        }}
      >
        {/* Logo */}
        <div
          style={{
            height: 64,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            borderBottom: `1px solid ${colorBorder}`,
          }}
        >
          <Space>
            <div
              style={{
                width: 32,
                height: 32,
                background: 'linear-gradient(135deg, #1677ff 0%, #69b1ff 100%)',
                borderRadius: 8,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: '#fff',
                fontWeight: 'bold',
                fontSize: 18,
              }}
            >
              M
            </div>
            {!collapsed && (
              <Text strong style={{ fontSize: 16 }}>
                MindFlow
              </Text>
            )}
          </Space>
        </div>

        {/* Navigation Menu */}
        <Menu
          mode="inline"
          selectedKeys={getSelectedKeys()}
          defaultOpenKeys={getOpenKeys()}
          items={menuItems}
          onClick={handleMenuClick}
          style={{ borderRight: 0, marginTop: 8 }}
        />
      </Sider>

      {/* Main Content Area */}
      <Layout style={{ marginLeft: collapsed ? 80 : 220, transition: 'all 0.2s' }}>
        {/* Header */}
        <Header
          style={{
            padding: '0 24px',
            background: colorBgContainer,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            borderBottom: `1px solid ${colorBorder}`,
            position: 'sticky',
            top: 0,
            zIndex: 100,
          }}
        >
          {/* Left: Collapse button */}
          <div
            onClick={() => setCollapsed(!collapsed)}
            style={{ cursor: 'pointer', fontSize: 18 }}
          >
            {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
          </div>

          {/* Right: User info */}
          <Space size="middle">
            {/* Search Button */}
            <Tooltip title={`${t('header.search')} (Ctrl+K)`}>
              <Button
                type="text"
                icon={<SearchOutlined />}
                onClick={() => setSearchOpen(true)}
                style={{ 
                  display: 'flex', 
                  alignItems: 'center',
                  gap: 4,
                }}
              >
                <span style={{ 
                  fontSize: 12, 
                  color: '#bfbfbf',
                  border: '1px solid #d9d9d9',
                  borderRadius: 4,
                  padding: '0 6px',
                  marginLeft: 4,
                }}>
                  ⌘K
                </span>
              </Button>
            </Tooltip>

            {/* AI Chat Quick Entry */}
            <Tooltip title={t('header.aiAssistant')}>
              <Button
                type="text"
                icon={<MessageOutlined />}
                onClick={() => navigate('/qa')}
                style={{ fontSize: 16 }}
              />
            </Tooltip>

            {/* Language Switcher */}
            <Dropdown
              menu={{
                items: [
                  { 
                    key: 'zh-CN', 
                    label: (
                      <Space>
                        🇨🇳 简体中文
                        {language === 'zh-CN' && <CheckOutlined style={{ color: '#1677ff' }} />}
                      </Space>
                    ),
                  },
                  { 
                    key: 'en-US', 
                    label: (
                      <Space>
                        🇺🇸 English
                        {language === 'en-US' && <CheckOutlined style={{ color: '#1677ff' }} />}
                      </Space>
                    ),
                  },
                ],
                onClick: ({ key }) => setLanguage(key as Language),
                selectedKeys: [language],
              }}
              placement="bottomRight"
            >
              <Button type="text" icon={<GlobalOutlined />} style={{ fontSize: 16 }} />
            </Dropdown>

            {/* Help Center */}
            <Tooltip title={t('header.help')}>
              <Button
                type="text"
                icon={<BookOutlined />}
                onClick={() => window.open('/docs', '_blank')}
                style={{ fontSize: 16 }}
              />
            </Tooltip>

            {/* Theme Switcher */}
            <ThemeSelector />
            
            {/* Notifications */}
            <Badge count={5} size="small">
              <BellOutlined 
                style={{ fontSize: 18, cursor: 'pointer' }} 
                onClick={() => navigate('/notifications')}
              />
            </Badge>

            {/* User dropdown */}
            <Dropdown
              menu={{ items: userMenuItems, onClick: handleUserMenuClick }}
              placement="bottomRight"
            >
              <Space style={{ cursor: 'pointer' }}>
                <Avatar
                  size="small"
                  icon={<UserOutlined />}
                  src={user?.avatar}
                />
                <Text>{user?.username || 'Admin'}</Text>
              </Space>
            </Dropdown>
          </Space>
        </Header>

        {/* Page Content */}
        <Content
          style={{
            margin: 24,
            padding: 24,
            minHeight: 280,
            background: colorBgContainer,
            borderRadius: borderRadiusLG,
          }}
        >
          <Outlet />
        </Content>
      </Layout>

      {/* Global Search Modal */}
      <GlobalSearch open={searchOpen} onClose={() => setSearchOpen(false)} />
    </Layout>
  )
}

export default MainLayout
