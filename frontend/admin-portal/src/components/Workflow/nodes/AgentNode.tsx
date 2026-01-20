/**
 * AI Agent 节点
 * 调用 AI 模型进行智能处理
 */

import React, { memo } from 'react'
import { NodeProps } from 'reactflow'
import { Tag, Tooltip } from 'antd'
import BaseNode from './BaseNode'
import type { AgentNodeData } from '@/types/workflow'

const AgentNode: React.FC<NodeProps<AgentNodeData>> = (props) => {
  const { data } = props

  const getModelInfo = () => {
    const models: Record<string, { label: string; color: string; icon: string }> = {
      'gpt-4': { label: 'GPT-4', color: '#10a37f', icon: '🟢' },
      'gpt-3.5-turbo': { label: 'GPT-3.5', color: '#10a37f', icon: '🟢' },
      'claude-3': { label: 'Claude 3', color: '#cc785c', icon: '🟠' },
      'gemini-pro': { label: 'Gemini', color: '#4285f4', icon: '🔵' },
      'custom': { label: '自定义', color: '#6b7280', icon: '⚙️' },
    }
    return models[data.model || 'gpt-4']
  }

  const modelInfo = getModelInfo()

  return (
    <BaseNode
      {...props}
      icon="🤖"
      color="#667eea"
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          <span>{modelInfo.icon}</span>
          <Tag 
            style={{ 
              margin: 0, 
              borderRadius: 6,
              background: `${modelInfo.color}15`,
              color: modelInfo.color,
              border: `1px solid ${modelInfo.color}30`,
            }}
          >
            {modelInfo.label}
          </Tag>
        </div>
        
        {data.systemPrompt && (
          <Tooltip title={data.systemPrompt}>
            <div style={{ 
              fontSize: 11, 
              color: '#64748b',
              background: '#f8fafc',
              padding: '6px 8px',
              borderRadius: 6,
              maxWidth: 160,
              overflow: 'hidden',
              textOverflow: 'ellipsis',
              whiteSpace: 'nowrap',
              cursor: 'help',
            }}>
              💬 {data.systemPrompt.slice(0, 30)}...
            </div>
          </Tooltip>
        )}

        <div style={{ display: 'flex', gap: 8, fontSize: 10, color: '#94a3b8' }}>
          {data.temperature !== undefined && (
            <span>🌡️ {data.temperature}</span>
          )}
          {data.maxTokens && (
            <span>📊 {data.maxTokens}</span>
          )}
        </div>
      </div>
    </BaseNode>
  )
}

export default memo(AgentNode)
