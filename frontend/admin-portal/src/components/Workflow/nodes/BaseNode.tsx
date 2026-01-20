/**
 * 基础节点组件
 * 所有自定义节点的基础样式和结构
 */

import React, { memo } from 'react'
import { Handle, Position, NodeProps } from 'reactflow'
import { motion } from 'framer-motion'
import { Tooltip } from 'antd'
import type { BaseNodeData } from '@/types/workflow'

interface BaseNodeProps extends NodeProps<BaseNodeData> {
  icon: string
  color: string
  children?: React.ReactNode
  handles?: {
    inputs?: { id: string; position?: Position; style?: React.CSSProperties }[]
    outputs?: { id: string; position?: Position; style?: React.CSSProperties; label?: string }[]
  }
}

const BaseNode: React.FC<BaseNodeProps> = memo(({ 
  data, 
  selected, 
  icon, 
  color, 
  children,
  handles = { inputs: [{ id: 'input' }], outputs: [{ id: 'output' }] }
}) => {
  return (
    <motion.div
      initial={{ scale: 0.8, opacity: 0 }}
      animate={{ scale: 1, opacity: 1 }}
      whileHover={{ scale: 1.02 }}
      style={{
        background: '#fff',
        borderRadius: 12,
        border: selected ? `2px solid ${color}` : '2px solid #e5e7eb',
        boxShadow: selected 
          ? `0 0 0 4px ${color}20, 0 10px 25px -5px rgba(0,0,0,0.1)` 
          : '0 4px 12px -2px rgba(0,0,0,0.08)',
        minWidth: 180,
        transition: 'all 0.2s ease',
      }}
    >
      {/* 输入端口 */}
      {handles.inputs?.map((input) => (
        <Handle
          key={input.id}
          type="target"
          position={input.position || Position.Left}
          id={input.id}
          style={{
            width: 12,
            height: 12,
            background: '#fff',
            border: `2px solid ${color}`,
            ...input.style,
          }}
        />
      ))}

      {/* 节点头部 */}
      <div
        style={{
          padding: '10px 14px',
          borderBottom: '1px solid #f1f5f9',
          display: 'flex',
          alignItems: 'center',
          gap: 10,
          background: `linear-gradient(135deg, ${color}10 0%, ${color}05 100%)`,
          borderRadius: '10px 10px 0 0',
        }}
      >
        <div
          style={{
            width: 32,
            height: 32,
            borderRadius: 8,
            background: `linear-gradient(135deg, ${color} 0%, ${color}dd 100%)`,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: 16,
            boxShadow: `0 4px 12px -2px ${color}40`,
          }}
        >
          {icon}
        </div>
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ 
            fontWeight: 600, 
            fontSize: 13, 
            color: '#1e293b',
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
          }}>
            {data.label}
          </div>
          {data.description && (
            <Tooltip title={data.description}>
              <div style={{ 
                fontSize: 11, 
                color: '#94a3b8',
                whiteSpace: 'nowrap',
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                maxWidth: 120,
                cursor: 'help',
              }}>
                {data.description}
              </div>
            </Tooltip>
          )}
        </div>
      </div>

      {/* 节点内容 */}
      {children && (
        <div style={{ padding: '10px 14px' }}>
          {children}
        </div>
      )}

      {/* 输出端口 */}
      {handles.outputs?.map((output) => (
        <Handle
          key={output.id}
          type="source"
          position={output.position || Position.Right}
          id={output.id}
          style={{
            width: 12,
            height: 12,
            background: color,
            border: '2px solid #fff',
            boxShadow: '0 2px 4px rgba(0,0,0,0.1)',
            ...output.style,
          }}
        />
      ))}
    </motion.div>
  )
})

BaseNode.displayName = 'BaseNode'

export default BaseNode
