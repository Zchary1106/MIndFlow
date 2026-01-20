/**
 * 工具节点
 * 执行特定的工具操作，如知识库检索、HTTP 请求等
 */

import React, { memo } from 'react'
import { NodeProps } from 'reactflow'
import { Tag, Tooltip } from 'antd'
import BaseNode from './BaseNode'
import type { ToolNodeData } from '@/types/workflow'

const ToolNode: React.FC<NodeProps<ToolNodeData>> = (props) => {
  const { data } = props

  const getToolInfo = () => {
    const tools: Record<string, { label: string; color: string; icon: string; desc: string }> = {
      'knowledge-retrieval': { 
        label: '知识库检索', 
        color: '#8b5cf6', 
        icon: '📚',
        desc: '从知识库中检索相关信息',
      },
      'http-request': { 
        label: 'HTTP 请求', 
        color: '#06b6d4', 
        icon: '🌐',
        desc: '发送 HTTP API 请求',
      },
      'code-executor': { 
        label: '代码执行', 
        color: '#f59e0b', 
        icon: '💻',
        desc: '执行 Python/JS 代码',
      },
      'data-transform': { 
        label: '数据转换', 
        color: '#10b981', 
        icon: '🔄',
        desc: '转换数据格式',
      },
      'text-parser': { 
        label: '文本解析', 
        color: '#ec4899', 
        icon: '📝',
        desc: '解析提取文本内容',
      },
      'database-query': { 
        label: '数据库查询', 
        color: '#3b82f6', 
        icon: '🗄️',
        desc: '执行数据库查询',
      },
      'email-sender': { 
        label: '邮件发送', 
        color: '#ef4444', 
        icon: '📧',
        desc: '发送邮件通知',
      },
      'file-operation': { 
        label: '文件操作', 
        color: '#84cc16', 
        icon: '📁',
        desc: '读写文件操作',
      },
    }
    return tools[data.toolType || 'knowledge-retrieval']
  }

  const toolInfo = getToolInfo()

  return (
    <BaseNode
      {...props}
      icon={toolInfo.icon}
      color={toolInfo.color}
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        <Tag 
          style={{ 
            margin: 0, 
            borderRadius: 6,
            background: `${toolInfo.color}15`,
            color: toolInfo.color,
            border: `1px solid ${toolInfo.color}30`,
            width: 'fit-content',
          }}
        >
          {toolInfo.label}
        </Tag>
        
        <Tooltip title={toolInfo.desc}>
          <div style={{ 
            fontSize: 11, 
            color: '#64748b',
            cursor: 'help',
          }}>
            {toolInfo.desc}
          </div>
        </Tooltip>

        {data.config && Object.keys(data.config).length > 0 && (
          <div style={{ 
            fontSize: 10, 
            color: '#94a3b8',
            background: '#f8fafc',
            padding: '4px 8px',
            borderRadius: 4,
          }}>
            ⚙️ 已配置 {Object.keys(data.config).length} 项参数
          </div>
        )}
      </div>
    </BaseNode>
  )
}

export default memo(ToolNode)
