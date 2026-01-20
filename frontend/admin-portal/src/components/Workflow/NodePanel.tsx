/**
 * 节点面板组件
 * 显示可拖拽的节点列表
 */

import React from 'react'
import { motion } from 'framer-motion'
import { Typography, Divider, Tooltip } from 'antd'

const { Text } = Typography

interface NodeTemplate {
  type: string
  label: string
  icon: string
  color: string
  description: string
}

const nodeTemplates: { category: string; nodes: NodeTemplate[] }[] = [
  {
    category: '输入',
    nodes: [
      { type: 'input', label: '文本输入', icon: '📝', color: '#3b82f6', description: '用户输入的文本内容' },
      { type: 'input', label: '文件上传', icon: '📁', color: '#3b82f6', description: '上传文件作为输入' },
      { type: 'input', label: 'Webhook', icon: '🔗', color: '#3b82f6', description: 'HTTP 触发器' },
      { type: 'input', label: '定时触发', icon: '⏰', color: '#3b82f6', description: '定时执行工作流' },
    ],
  },
  {
    category: 'AI 模型',
    nodes: [
      { type: 'agent', label: 'GPT-4', icon: '🤖', color: '#10a37f', description: 'OpenAI GPT-4 模型' },
      { type: 'agent', label: 'Claude 3', icon: '🤖', color: '#cc785c', description: 'Anthropic Claude 3' },
      { type: 'agent', label: 'Gemini', icon: '🤖', color: '#4285f4', description: 'Google Gemini Pro' },
      { type: 'agent', label: '自定义模型', icon: '⚙️', color: '#6b7280', description: '自定义 AI 模型' },
    ],
  },
  {
    category: '工具',
    nodes: [
      { type: 'tool', label: '知识库检索', icon: '📚', color: '#8b5cf6', description: '从知识库检索信息' },
      { type: 'tool', label: 'HTTP 请求', icon: '🌐', color: '#06b6d4', description: '发送 HTTP 请求' },
      { type: 'tool', label: '代码执行', icon: '💻', color: '#f59e0b', description: '执行代码脚本' },
      { type: 'tool', label: '数据转换', icon: '🔄', color: '#10b981', description: '转换数据格式' },
    ],
  },
  {
    category: '逻辑',
    nodes: [
      { type: 'condition', label: '条件判断', icon: '🔀', color: '#f59e0b', description: '根据条件分支' },
    ],
  },
  {
    category: '输出',
    nodes: [
      { type: 'output', label: '文本输出', icon: '💬', color: '#10b981', description: '输出文本结果' },
      { type: 'output', label: '保存文件', icon: '💾', color: '#10b981', description: '保存到文件' },
      { type: 'output', label: '发送通知', icon: '🔔', color: '#10b981', description: '发送消息通知' },
      { type: 'output', label: 'API 响应', icon: '📤', color: '#10b981', description: '返回 API 响应' },
    ],
  },
]

interface NodePanelProps {
  onDragStart?: (event: React.DragEvent, nodeType: string, nodeData: any) => void
}

const NodePanel: React.FC<NodePanelProps> = ({ onDragStart }) => {
  const handleDragStart = (event: React.DragEvent, node: NodeTemplate) => {
    const nodeData = {
      type: node.type,
      label: node.label,
      icon: node.icon,
      color: node.color,
    }
    event.dataTransfer.setData('application/reactflow', JSON.stringify(nodeData))
    event.dataTransfer.effectAllowed = 'move'
    
    onDragStart?.(event, node.type, nodeData)
  }

  return (
    <motion.div
      initial={{ x: -20, opacity: 0 }}
      animate={{ x: 0, opacity: 1 }}
      style={{
        width: 260,
        height: '100%',
        background: 'rgba(255, 255, 255, 0.95)',
        backdropFilter: 'blur(10px)',
        borderRight: '1px solid #e2e8f0',
        padding: 16,
        overflowY: 'auto',
      }}
    >
      <div style={{ marginBottom: 16 }}>
        <Text strong style={{ fontSize: 16 }}>🧩 节点库</Text>
        <div style={{ fontSize: 12, color: '#64748b', marginTop: 4 }}>
          拖拽节点到画布中
        </div>
      </div>

      {nodeTemplates.map((category, categoryIndex) => (
        <motion.div
          key={category.category}
          initial={{ opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: categoryIndex * 0.1 }}
        >
          <Divider style={{ margin: '12px 0', fontSize: 12 }}>
            {category.category}
          </Divider>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {category.nodes.map((node, nodeIndex) => (
              <Tooltip key={nodeIndex} title={node.description} placement="right">
                <div
                  draggable
                  onDragStart={(e) => handleDragStart(e, node)}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 10,
                    padding: '10px 12px',
                    background: '#fff',
                    borderRadius: 8,
                    border: '1px solid #e2e8f0',
                    cursor: 'grab',
                    transition: 'all 0.2s ease',
                  }}
                  onMouseEnter={(e) => {
                    e.currentTarget.style.borderColor = node.color
                    e.currentTarget.style.boxShadow = `0 2px 8px ${node.color}20`
                    e.currentTarget.style.transform = 'scale(1.02) translateX(4px)'
                  }}
                  onMouseLeave={(e) => {
                    e.currentTarget.style.borderColor = '#e2e8f0'
                    e.currentTarget.style.boxShadow = 'none'
                    e.currentTarget.style.transform = 'scale(1) translateX(0)'
                  }}
                >
                  <div
                    style={{
                      width: 32,
                      height: 32,
                      borderRadius: 8,
                      background: `${node.color}15`,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      fontSize: 16,
                    }}
                  >
                    {node.icon}
                  </div>
                  <div style={{ flex: 1 }}>
                    <div style={{ 
                      fontSize: 13, 
                      fontWeight: 500, 
                      color: '#1e293b',
                    }}>
                      {node.label}
                    </div>
                  </div>
                  <div style={{ 
                    fontSize: 10, 
                    color: '#94a3b8',
                  }}>
                    ⋮⋮
                  </div>
                </div>
              </Tooltip>
            ))}
          </div>
        </motion.div>
      ))}

      <div style={{ 
        marginTop: 24, 
        padding: 12, 
        background: 'linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%)',
        borderRadius: 8,
        border: '1px dashed #7dd3fc',
      }}>
        <div style={{ fontSize: 12, color: '#0284c7', fontWeight: 500 }}>
          💡 提示
        </div>
        <div style={{ fontSize: 11, color: '#64748b', marginTop: 4 }}>
          连接节点：从节点的输出端点拖拽到另一个节点的输入端点
        </div>
      </div>
    </motion.div>
  )
}

export default NodePanel
