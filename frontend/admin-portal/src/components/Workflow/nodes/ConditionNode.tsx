/**
 * 条件分支节点
 * 根据条件判断走不同的分支
 */

import React, { memo } from 'react'
import { NodeProps, Position, Handle } from 'reactflow'
import { motion } from 'framer-motion'
import type { ConditionNodeData } from '@/types/workflow'

const ConditionNode: React.FC<NodeProps<ConditionNodeData>> = (props) => {
  const { data, selected } = props

  const getOperatorLabel = () => {
    const operators: Record<string, string> = {
      'equals': '等于',
      'not_equals': '不等于',
      'contains': '包含',
      'greater_than': '大于',
      'less_than': '小于',
      'is_empty': '为空',
      'not_empty': '不为空',
      'regex': '正则匹配',
    }
    return operators[data.operator || 'equals']
  }

  return (
    <motion.div
      initial={{ scale: 0.8, opacity: 0 }}
      animate={{ scale: 1, opacity: 1 }}
      whileHover={{ scale: 1.02 }}
      style={{
        position: 'relative',
        width: 120,
        height: 120,
        transform: 'rotate(45deg)',
        background: 'linear-gradient(135deg, #f59e0b 0%, #d97706 100%)',
        borderRadius: 12,
        boxShadow: selected 
          ? '0 0 0 2px #f59e0b, 0 8px 20px rgba(245, 158, 11, 0.3)'
          : '0 4px 12px rgba(0, 0, 0, 0.1)',
        cursor: 'pointer',
        transition: 'all 0.2s ease',
      }}
    >
      {/* Input Handle - Top */}
      <Handle
        type="target"
        position={Position.Top}
        style={{
          width: 12,
          height: 12,
          background: '#fff',
          border: '2px solid #f59e0b',
          transform: 'rotate(-45deg) translate(-50%, -50%)',
          top: '15%',
          left: '15%',
        }}
      />
      
      {/* True Handle - Right */}
      <Handle
        type="source"
        position={Position.Right}
        id="true"
        style={{
          width: 12,
          height: 12,
          background: '#10b981',
          border: '2px solid #fff',
          transform: 'rotate(-45deg) translate(50%, -50%)',
          top: '15%',
          right: '15%',
        }}
      />
      
      {/* False Handle - Bottom */}
      <Handle
        type="source"
        position={Position.Bottom}
        id="false"
        style={{
          width: 12,
          height: 12,
          background: '#ef4444',
          border: '2px solid #fff',
          transform: 'rotate(-45deg) translate(50%, 50%)',
          bottom: '15%',
          right: '15%',
        }}
      />

      {/* Content - Rotated back */}
      <div
        style={{
          position: 'absolute',
          top: '50%',
          left: '50%',
          transform: 'translate(-50%, -50%) rotate(-45deg)',
          textAlign: 'center',
          width: 100,
        }}
      >
        <div style={{ fontSize: 24, marginBottom: 4 }}>🔀</div>
        <div style={{ 
          fontSize: 11, 
          fontWeight: 600, 
          color: '#fff',
          textShadow: '0 1px 2px rgba(0,0,0,0.2)',
        }}>
          {data.label || '条件判断'}
        </div>
        <div style={{ 
          fontSize: 10, 
          color: 'rgba(255,255,255,0.8)',
          marginTop: 2,
        }}>
          {getOperatorLabel()}
        </div>
      </div>

      {/* Branch Labels */}
      <div style={{
        position: 'absolute',
        top: '-5px',
        right: '-35px',
        transform: 'rotate(-45deg)',
        fontSize: 10,
        color: '#10b981',
        fontWeight: 600,
      }}>
        ✓ True
      </div>
      <div style={{
        position: 'absolute',
        bottom: '-35px',
        right: '-5px',
        transform: 'rotate(-45deg)',
        fontSize: 10,
        color: '#ef4444',
        fontWeight: 600,
      }}>
        ✗ False
      </div>
    </motion.div>
  )
}

export default memo(ConditionNode)
