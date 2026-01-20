/**
 * 工作流设计器页面
 * DIY Agent 组合功能
 */

import React from 'react'
import { motion } from 'framer-motion'
import { WorkflowCanvas } from '@/components/Workflow'

const WorkflowDesigner: React.FC = () => {
  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      style={{
        height: 'calc(100vh - 64px)',
        width: '100%',
        overflow: 'hidden',
      }}
    >
      <WorkflowCanvas />
    </motion.div>
  )
}

export default WorkflowDesigner
