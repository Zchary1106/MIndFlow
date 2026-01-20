/**
 * 输出节点
 * 工作流的结束点
 */

import React, { memo } from 'react'
import { NodeProps } from 'reactflow'
import { Tag } from 'antd'
import BaseNode from './BaseNode'
import type { OutputNodeData } from '@/types/workflow'

const OutputNode: React.FC<NodeProps<OutputNodeData>> = (props) => {
  const { data } = props

  const getOutputTypeLabel = () => {
    const types: Record<string, { label: string; color: string }> = {
      text: { label: '文本输出', color: 'blue' },
      file: { label: '文件保存', color: 'green' },
      notification: { label: '发送通知', color: 'orange' },
      webhook: { label: 'Webhook', color: 'purple' },
    }
    return types[data.outputType || 'text']
  }

  const typeInfo = getOutputTypeLabel()

  return (
    <BaseNode
      {...props}
      icon="📤"
      color="#f59e0b"
      handles={{
        inputs: [{ id: 'input' }],
        outputs: [],  // 输出节点没有输出端口
      }}
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
        <Tag color={typeInfo.color} style={{ margin: 0, borderRadius: 6, width: 'fit-content' }}>
          {typeInfo.label}
        </Tag>
        {data.format && (
          <span style={{ fontSize: 11, color: '#94a3b8' }}>
            格式: {data.format}
          </span>
        )}
      </div>
    </BaseNode>
  )
}

export default memo(OutputNode)
