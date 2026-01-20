/**
 * 输入节点
 * 工作流的起始点
 */

import React, { memo } from 'react'
import { NodeProps } from 'reactflow'
import { Tag } from 'antd'
import BaseNode from './BaseNode'
import type { InputNodeData } from '@/types/workflow'

const InputNode: React.FC<NodeProps<InputNodeData>> = (props) => {
  const { data } = props

  const getInputTypeLabel = () => {
    const types: Record<string, { label: string; color: string }> = {
      text: { label: '文本输入', color: 'blue' },
      file: { label: '文件上传', color: 'green' },
      webhook: { label: 'Webhook', color: 'purple' },
      schedule: { label: '定时触发', color: 'orange' },
    }
    return types[data.inputType || 'text']
  }

  const typeInfo = getInputTypeLabel()

  return (
    <BaseNode
      {...props}
      icon="📥"
      color="#10b981"
      handles={{
        inputs: [],  // 输入节点没有输入端口
        outputs: [{ id: 'output' }],
      }}
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
        <Tag color={typeInfo.color} style={{ margin: 0, borderRadius: 6, width: 'fit-content' }}>
          {typeInfo.label}
        </Tag>
        {data.placeholder && (
          <span style={{ fontSize: 11, color: '#94a3b8' }}>
            提示: {data.placeholder}
          </span>
        )}
      </div>
    </BaseNode>
  )
}

export default memo(InputNode)
