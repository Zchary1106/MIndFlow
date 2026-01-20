import React, { useState, useEffect, useCallback, useMemo } from 'react'
import { Modal, Input, Typography, Empty, theme } from 'antd'
import {
  SearchOutlined,
  FileTextOutlined,
  QuestionCircleOutlined,
  ScheduleOutlined,
  RobotOutlined,
  SettingOutlined,
  DashboardOutlined,
  UserOutlined,
  BellOutlined,
  EnterOutlined,
} from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'

const { Text } = Typography

// 搜索项类型
interface SearchItem {
  id: string
  title: string
  description?: string
  type: 'page' | 'document' | 'qa' | 'task' | 'agent' | 'action'
  path?: string
  icon: React.ReactNode
  tags?: string[]
  keywords?: string[]
}

// 预定义的快速导航项
const navigationItems: SearchItem[] = [
  {
    id: 'nav-dashboard',
    title: '控制台',
    description: '查看系统概览和统计数据',
    type: 'page',
    path: '/dashboard',
    icon: <DashboardOutlined />,
    tags: ['首页', '概览'],
    keywords: ['dashboard', 'home', '首页', '概览', '统计'],
  },
  {
    id: 'nav-documents',
    title: '文档管理',
    description: '上传和管理知识库文档',
    type: 'page',
    path: '/documents',
    icon: <FileTextOutlined />,
    tags: ['知识库'],
    keywords: ['document', 'file', '文档', '文件', '上传', '知识库'],
  },
  {
    id: 'nav-qa',
    title: '智能问答',
    description: '与 AI 助手进行对话',
    type: 'page',
    path: '/qa',
    icon: <QuestionCircleOutlined />,
    tags: ['AI', '对话'],
    keywords: ['qa', 'chat', 'ai', '问答', '对话', '聊天', '智能'],
  },
  {
    id: 'nav-agents',
    title: 'AI Agents',
    description: '管理和使用 AI 智能体',
    type: 'page',
    path: '/agents',
    icon: <RobotOutlined />,
    tags: ['智能体'],
    keywords: ['agent', 'bot', '智能体', '机器人', 'ai'],
  },
  {
    id: 'nav-tasks',
    title: '任务调度',
    description: '管理定时任务和工作流',
    type: 'page',
    path: '/tasks',
    icon: <ScheduleOutlined />,
    tags: ['定时', '调度'],
    keywords: ['task', 'schedule', 'job', '任务', '调度', '定时', '工作流'],
  },
  {
    id: 'nav-settings',
    title: '系统设置',
    description: '配置系统参数和偏好',
    type: 'page',
    path: '/settings',
    icon: <SettingOutlined />,
    tags: ['配置'],
    keywords: ['settings', 'config', '设置', '配置', '系统'],
  },
  {
    id: 'nav-profile',
    title: '个人资料',
    description: '查看和编辑个人信息',
    type: 'page',
    path: '/profile',
    icon: <UserOutlined />,
    tags: ['用户'],
    keywords: ['profile', 'user', '个人', '资料', '用户', '头像'],
  },
  {
    id: 'nav-notifications',
    title: '通知中心',
    description: '查看系统通知和消息',
    type: 'page',
    path: '/notifications',
    icon: <BellOutlined />,
    tags: ['消息'],
    keywords: ['notification', 'message', '通知', '消息', '提醒'],
  },
]

// 快捷操作
const quickActions: SearchItem[] = [
  {
    id: 'action-upload',
    title: '上传文档',
    description: '快速上传新文档到知识库',
    type: 'action',
    path: '/documents?action=upload',
    icon: <FileTextOutlined />,
    tags: ['快捷'],
    keywords: ['upload', '上传', '新建', '添加'],
  },
  {
    id: 'action-new-task',
    title: '创建任务',
    description: '创建新的定时任务',
    type: 'action',
    path: '/tasks?action=create',
    icon: <ScheduleOutlined />,
    tags: ['快捷'],
    keywords: ['create', 'new', 'task', '创建', '新建', '任务'],
  },
  {
    id: 'action-new-agent',
    title: '创建 Agent',
    description: '创建新的 AI 智能体',
    type: 'action',
    path: '/agents?action=create',
    icon: <RobotOutlined />,
    tags: ['快捷'],
    keywords: ['create', 'new', 'agent', '创建', '新建', '智能体'],
  },
]

// 所有可搜索项
const allSearchItems = [...navigationItems, ...quickActions]

interface GlobalSearchProps {
  open: boolean
  onClose: () => void
}

const GlobalSearch: React.FC<GlobalSearchProps> = ({ open, onClose }) => {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [searchValue, setSearchValue] = useState('')
  const [selectedIndex, setSelectedIndex] = useState(0)
  const { token } = theme.useToken()

  // 搜索结果
  const searchResults = useMemo(() => {
    if (!searchValue.trim()) {
      return allSearchItems.slice(0, 8) // 默认显示前8个
    }

    const query = searchValue.toLowerCase()
    return allSearchItems.filter((item) => {
      const titleMatch = item.title.toLowerCase().includes(query)
      const descMatch = item.description?.toLowerCase().includes(query)
      const keywordMatch = item.keywords?.some((k) => k.toLowerCase().includes(query))
      const tagMatch = item.tags?.some((t) => t.toLowerCase().includes(query))
      return titleMatch || descMatch || keywordMatch || tagMatch
    })
  }, [searchValue])

  // 分组显示
  const groupedResults = useMemo(() => {
    const pages = searchResults.filter(item => item.type === 'page')
    const actions = searchResults.filter(item => item.type === 'action')
    return { pages, actions }
  }, [searchResults])

  // 重置选中索引
  useEffect(() => {
    setSelectedIndex(0)
  }, [searchResults])

  // 清空搜索
  useEffect(() => {
    if (open) {
      setSearchValue('')
      setSelectedIndex(0)
    }
  }, [open])

  // 键盘导航
  const handleKeyDown = useCallback(
    (e: React.KeyboardEvent) => {
      switch (e.key) {
        case 'ArrowDown':
          e.preventDefault()
          setSelectedIndex((prev) => Math.min(prev + 1, searchResults.length - 1))
          break
        case 'ArrowUp':
          e.preventDefault()
          setSelectedIndex((prev) => Math.max(prev - 1, 0))
          break
        case 'Enter':
          e.preventDefault()
          if (searchResults[selectedIndex]) {
            handleSelect(searchResults[selectedIndex])
          }
          break
        case 'Escape':
          onClose()
          break
      }
    },
    [searchResults, selectedIndex, onClose]
  )

  // 选择项目
  const handleSelect = (item: SearchItem) => {
    if (item.path) {
      navigate(item.path)
    }
    onClose()
  }

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      closable={false}
      width={640}
      styles={{
        body: { padding: 0 },
        mask: { backgroundColor: 'rgba(0, 0, 0, 0.6)', backdropFilter: 'blur(4px)' },
        content: { 
          borderRadius: 16,
          overflow: 'hidden',
          boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.25)',
        },
      }}
      style={{ top: 80 }}
    >
      <div 
        onKeyDown={handleKeyDown}
        style={{ 
          background: token.colorBgElevated,
          borderRadius: 16,
          overflow: 'hidden',
        }}
      >
        {/* 搜索输入框 - 现代风格 */}
        <div 
          style={{ 
            padding: '20px 20px 16px',
            borderBottom: `1px solid ${token.colorBorderSecondary}`,
          }}
        >
          <div 
            style={{ 
              display: 'flex',
              alignItems: 'center',
              gap: 12,
              background: token.colorFillTertiary,
              borderRadius: 12,
              padding: '12px 16px',
              transition: 'all 0.2s',
            }}
          >
            <SearchOutlined style={{ fontSize: 20, color: token.colorTextSecondary }} />
            <Input
              autoFocus
              placeholder={t('globalSearch.placeholder')}
              value={searchValue}
              onChange={(e) => setSearchValue(e.target.value)}
              variant="borderless"
              style={{ 
                fontSize: 16,
                padding: 0,
                background: 'transparent',
              }}
            />
            <kbd 
              style={{ 
                background: token.colorBgContainer,
                border: `1px solid ${token.colorBorder}`,
                borderRadius: 6,
                padding: '2px 8px',
                fontSize: 12,
                color: token.colorTextSecondary,
                fontFamily: 'inherit',
                whiteSpace: 'nowrap',
              }}
            >
              ESC
            </kbd>
          </div>
        </div>

        {/* 搜索结果 */}
        <div style={{ maxHeight: 420, overflowY: 'auto' }}>
          {searchResults.length === 0 ? (
            <Empty
              description={
                <span style={{ color: token.colorTextSecondary }}>
                  {t('globalSearch.noResults')} "<Text strong>{searchValue}</Text>"
                </span>
              }
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              style={{ padding: '48px 0' }}
            />
          ) : (
            <>
              {/* 页面导航分组 */}
              {groupedResults.pages.length > 0 && (
                <div style={{ padding: '8px 0' }}>
                  <div 
                    style={{ 
                      padding: '8px 20px',
                      fontSize: 11,
                      fontWeight: 600,
                      color: token.colorTextSecondary,
                      textTransform: 'uppercase',
                      letterSpacing: '0.5px',
                    }}
                  >
                    {t('globalSearch.pages')}
                  </div>
                  {groupedResults.pages.map((item) => {
                    const globalIndex = searchResults.indexOf(item)
                    return (
                      <SearchResultItem
                        key={item.id}
                        item={item}
                        isSelected={globalIndex === selectedIndex}
                        onClick={() => handleSelect(item)}
                        onMouseEnter={() => setSelectedIndex(globalIndex)}
                        token={token}
                      />
                    )
                  })}
                </div>
              )}

              {/* 快捷操作分组 */}
              {groupedResults.actions.length > 0 && (
                <div style={{ padding: '8px 0' }}>
                  <div 
                    style={{ 
                      padding: '8px 20px',
                      fontSize: 11,
                      fontWeight: 600,
                      color: token.colorTextSecondary,
                      textTransform: 'uppercase',
                      letterSpacing: '0.5px',
                    }}
                  >
                    {t('globalSearch.quickActions')}
                  </div>
                  {groupedResults.actions.map((item) => {
                    const globalIndex = searchResults.indexOf(item)
                    return (
                      <SearchResultItem
                        key={item.id}
                        item={item}
                        isSelected={globalIndex === selectedIndex}
                        onClick={() => handleSelect(item)}
                        onMouseEnter={() => setSelectedIndex(globalIndex)}
                        token={token}
                      />
                    )
                  })}
                </div>
              )}
            </>
          )}
        </div>

        {/* 底部快捷键提示 - 现代风格 */}
        <div
          style={{
            padding: '12px 20px',
            borderTop: `1px solid ${token.colorBorderSecondary}`,
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            background: token.colorFillQuaternary,
          }}
        >
          <div style={{ display: 'flex', gap: 16 }}>
            <KeyboardHint keys={['↑', '↓']} label={t('globalSearch.navigate')} token={token} />
            <KeyboardHint keys={['↵']} label={t('globalSearch.openPage')} token={token} />
            <KeyboardHint keys={['ESC']} label={t('common.close')} token={token} />
          </div>
          <Text type="secondary" style={{ fontSize: 12 }}>
            {t('globalSearch.poweredBy')}
          </Text>
        </div>
      </div>
    </Modal>
  )
}

// 搜索结果项组件
interface SearchResultItemProps {
  item: SearchItem
  isSelected: boolean
  onClick: () => void
  onMouseEnter: () => void
  token: any
}

const SearchResultItem: React.FC<SearchResultItemProps> = ({
  item,
  isSelected,
  onClick,
  onMouseEnter,
  token,
}) => {
  const getIconBgColor = (type: SearchItem['type']) => {
    switch (type) {
      case 'page': return 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)'
      case 'action': return 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)'
      case 'document': return 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)'
      case 'qa': return 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)'
      case 'task': return 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)'
      case 'agent': return 'linear-gradient(135deg, #a8edea 0%, #fed6e3 100%)'
      default: return token.colorPrimary
    }
  }

  return (
    <div
      onClick={onClick}
      onMouseEnter={onMouseEnter}
      style={{
        display: 'flex',
        alignItems: 'center',
        padding: '10px 20px',
        cursor: 'pointer',
        background: isSelected ? token.colorFillSecondary : 'transparent',
        transition: 'all 0.15s ease',
        gap: 14,
      }}
    >
      {/* 图标 */}
      <div
        style={{
          width: 40,
          height: 40,
          borderRadius: 10,
          background: getIconBgColor(item.type),
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: '#fff',
          fontSize: 18,
          flexShrink: 0,
          boxShadow: isSelected ? '0 4px 12px rgba(0,0,0,0.15)' : 'none',
          transition: 'all 0.15s ease',
        }}
      >
        {item.icon}
      </div>

      {/* 内容 */}
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ 
          display: 'flex', 
          alignItems: 'center', 
          gap: 8,
          marginBottom: 2,
        }}>
          <Text 
            strong 
            style={{ 
              fontSize: 14,
              color: isSelected ? token.colorText : token.colorText,
            }}
          >
            {item.title}
          </Text>
        </div>
        {item.description && (
          <Text 
            type="secondary" 
            style={{ 
              fontSize: 12,
              display: 'block',
              overflow: 'hidden',
              textOverflow: 'ellipsis',
              whiteSpace: 'nowrap',
            }}
          >
            {item.description}
          </Text>
        )}
      </div>

      {/* 右侧提示 */}
      {isSelected && (
        <div 
          style={{ 
            display: 'flex', 
            alignItems: 'center', 
            gap: 6,
            color: token.colorTextSecondary,
          }}
        >
          <span style={{ fontSize: 12 }}>打开</span>
          <EnterOutlined style={{ fontSize: 12 }} />
        </div>
      )}
    </div>
  )
}

// 键盘快捷键提示组件
interface KeyboardHintProps {
  keys: string[]
  label: string
  token: any
}

const KeyboardHint: React.FC<KeyboardHintProps> = ({ keys, label, token }) => (
  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
    {keys.map((key, index) => (
      <kbd
        key={index}
        style={{
          background: token.colorBgContainer,
          border: `1px solid ${token.colorBorder}`,
          borderRadius: 5,
          padding: '2px 6px',
          fontSize: 11,
          fontWeight: 500,
          color: token.colorTextSecondary,
          fontFamily: 'inherit',
          minWidth: 20,
          textAlign: 'center',
          boxShadow: '0 1px 2px rgba(0,0,0,0.05)',
        }}
      >
        {key}
      </kbd>
    ))}
    <span style={{ fontSize: 12, color: token.colorTextSecondary }}>{label}</span>
  </div>
)

export default GlobalSearch
