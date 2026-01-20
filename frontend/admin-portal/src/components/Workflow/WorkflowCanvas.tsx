/**
 * 工作流画布组件
 * 使用 React Flow 实现可视化编辑
 */

import React, { useCallback, useRef, useState } from 'react'
import ReactFlow, {
  ReactFlowProvider,
  Background,
  Controls,
  MiniMap,
  Node,
  BackgroundVariant,
  ConnectionLineType,
  MarkerType,
  NodeMouseHandler,
} from 'reactflow'
import { motion } from 'framer-motion'
import { Button, message, Tooltip, Space } from 'antd'
import { 
  PlayCircleOutlined, 
  SaveOutlined, 
  ClearOutlined,
  UndoOutlined,
  RedoOutlined,
  FullscreenOutlined,
} from '@ant-design/icons'
import 'reactflow/dist/style.css'

import {
  InputNode,
  OutputNode,
  AgentNode,
  ConditionNode,
  ToolNode,
} from './nodes'
import NodePanel from './NodePanel'
import NodeConfigPanel from './NodeConfigPanel'
import { useWorkflowStore, useCanUndo, useCanRedo } from '@/store/workflowStore'

// 自定义节点类型映射
const nodeTypes = {
  input: InputNode,
  output: OutputNode,
  agent: AgentNode,
  condition: ConditionNode,
  tool: ToolNode,
}

// 初始节点（示例）
const defaultNodes: Node[] = [
  {
    id: '1',
    type: 'input',
    position: { x: 100, y: 200 },
    data: { 
      label: '用户输入', 
      inputType: 'text',
      description: '接收用户的问题',
    },
  },
  {
    id: '2',
    type: 'agent',
    position: { x: 400, y: 100 },
    data: { 
      label: 'AI 助手', 
      model: 'gpt-4',
      systemPrompt: '你是一个智能助手，帮助用户解答问题',
      temperature: 0.7,
    },
  },
  {
    id: '3',
    type: 'tool',
    position: { x: 400, y: 300 },
    data: { 
      label: '知识检索', 
      toolType: 'knowledge-retrieval',
      config: { topK: 5 },
    },
  },
  {
    id: '4',
    type: 'output',
    position: { x: 700, y: 200 },
    data: { 
      label: '回复输出', 
      outputType: 'text',
    },
  },
]

// 初始边（示例）
const defaultEdges = [
  {
    id: 'e1-2',
    source: '1',
    target: '2',
    animated: true,
    style: { stroke: '#667eea', strokeWidth: 2 },
    markerEnd: { type: MarkerType.ArrowClosed, color: '#667eea' },
  },
  {
    id: 'e1-3',
    source: '1',
    target: '3',
    animated: true,
    style: { stroke: '#8b5cf6', strokeWidth: 2 },
    markerEnd: { type: MarkerType.ArrowClosed, color: '#8b5cf6' },
  },
  {
    id: 'e2-4',
    source: '2',
    target: '4',
    animated: true,
    style: { stroke: '#10b981', strokeWidth: 2 },
    markerEnd: { type: MarkerType.ArrowClosed, color: '#10b981' },
  },
  {
    id: 'e3-4',
    source: '3',
    target: '4',
    animated: true,
    style: { stroke: '#10b981', strokeWidth: 2 },
    markerEnd: { type: MarkerType.ArrowClosed, color: '#10b981' },
  },
]

interface WorkflowCanvasProps {
  showConfigPanel?: boolean
}

const WorkflowCanvas: React.FC<WorkflowCanvasProps> = ({ showConfigPanel = true }) => {
  const reactFlowWrapper = useRef<HTMLDivElement>(null)
  const [reactFlowInstance, setReactFlowInstance] = useState<any>(null)
  
  // 从 Store 获取状态和方法
  const {
    nodes,
    edges,
    selectedNodeId,
    isDirty,
    isRunning,
    setNodes,
    setEdges,
    onNodesChange,
    onEdgesChange,
    onConnect,
    addNode,
    selectNode,
    saveWorkflow,
    clearCanvas,
    startRunning,
    stopRunning,
    undo,
    redo,
  } = useWorkflowStore()
  
  const canUndo = useCanUndo()
  const canRedo = useCanRedo()

  // 初始化默认节点（如果为空）
  React.useEffect(() => {
    if (nodes.length === 0) {
      setNodes(defaultNodes as any)
      setEdges(defaultEdges as any)
    }
  }, [])

  // 处理节点点击
  const onNodeClick: NodeMouseHandler = useCallback((_, node) => {
    selectNode(node.id)
  }, [selectNode])

  // 处理画布点击（取消选中）
  const onPaneClick = useCallback(() => {
    selectNode(null)
  }, [selectNode])

  // 处理拖放
  const onDragOver = useCallback((event: React.DragEvent) => {
    event.preventDefault()
    event.dataTransfer.dropEffect = 'move'
  }, [])

  const onDrop = useCallback(
    (event: React.DragEvent) => {
      event.preventDefault()

      const data = event.dataTransfer.getData('application/reactflow')
      if (!data || !reactFlowInstance) return

      const nodeData = JSON.parse(data)
      const position = reactFlowInstance.screenToFlowPosition({
        x: event.clientX,
        y: event.clientY,
      })

      const newNode: Node = {
        id: `${nodeData.type}_${Date.now()}`,
        type: nodeData.type,
        position,
        data: {
          label: nodeData.label,
          ...getDefaultNodeData(nodeData.type, nodeData.label),
        },
      }

      addNode(newNode as any)
      message.success(`已添加节点: ${nodeData.label}`)
    },
    [reactFlowInstance, addNode]
  )

  // 获取默认节点数据
  const getDefaultNodeData = (type: string, label: string) => {
    switch (type) {
      case 'input':
        return { 
          inputType: label.includes('文件') ? 'file' : label.includes('Webhook') ? 'webhook' : label.includes('定时') ? 'schedule' : 'text',
        }
      case 'output':
        return { 
          outputType: label.includes('文件') ? 'file' : label.includes('通知') ? 'notification' : label.includes('API') ? 'api' : 'text',
        }
      case 'agent':
        return { 
          model: label.includes('GPT') ? 'gpt-4' : label.includes('Claude') ? 'claude-3' : label.includes('Gemini') ? 'gemini-pro' : 'custom',
          temperature: 0.7,
        }
      case 'tool':
        return {
          toolType: label.includes('知识') ? 'knowledge-retrieval' : label.includes('HTTP') ? 'http-request' : label.includes('代码') ? 'code-executor' : 'data-transform',
        }
      case 'condition':
        return {
          operator: 'equals',
          conditions: [],
        }
      default:
        return {}
    }
  }

  // 运行工作流
  const handleRun = () => {
    if (isRunning) {
      stopRunning()
      message.info('工作流已停止')
    } else {
      startRunning()
      message.info('工作流开始运行...')
      // TODO: 实现工作流执行逻辑
      setTimeout(() => {
        stopRunning()
        message.success('工作流执行完成')
      }, 3000)
    }
  }

  // 保存工作流
  const handleSave = () => {
    const workflow = saveWorkflow()
    if (workflow) {
      console.log('Workflow saved:', workflow)
      message.success('工作流已保存')
    }
  }

  // 清空画布
  const handleClear = () => {
    clearCanvas()
    message.info('画布已清空')
  }

  // 全屏
  const handleFullscreen = () => {
    if (reactFlowWrapper.current) {
      if (document.fullscreenElement) {
        document.exitFullscreen()
      } else {
        reactFlowWrapper.current.requestFullscreen()
      }
    }
  }

  return (
    <div style={{ display: 'flex', height: '100%', width: '100%' }}>
      {/* 节点面板 */}
      <NodePanel />
      
      {/* 画布区域 */}
      <div style={{ flex: 1, position: 'relative' }}>
        {/* 工具栏 */}
        <motion.div
          initial={{ y: -20, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
          style={{
            position: 'absolute',
            top: 16,
            left: '50%',
            transform: 'translateX(-50%)',
            zIndex: 10,
            display: 'flex',
            gap: 8,
            padding: '8px 16px',
            background: 'rgba(255, 255, 255, 0.95)',
            backdropFilter: 'blur(10px)',
            borderRadius: 12,
            boxShadow: '0 4px 12px rgba(0, 0, 0, 0.1)',
          }}
        >
          <Space size={4}>
            <Tooltip title="撤销 (Ctrl+Z)">
              <Button
                icon={<UndoOutlined />}
                onClick={undo}
                disabled={!canUndo}
              />
            </Tooltip>
            <Tooltip title="重做 (Ctrl+Y)">
              <Button
                icon={<RedoOutlined />}
                onClick={redo}
                disabled={!canRedo}
              />
            </Tooltip>
          </Space>

          <div style={{ width: 1, background: '#e2e8f0', margin: '0 8px' }} />

          <Button 
            type="primary" 
            icon={<PlayCircleOutlined />}
            onClick={handleRun}
            loading={isRunning}
            style={{
              background: isRunning 
                ? '#ef4444' 
                : 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
              border: 'none',
            }}
          >
            {isRunning ? '停止' : '运行'}
          </Button>
          <Button 
            icon={<SaveOutlined />}
            onClick={handleSave}
          >
            保存 {isDirty && '*'}
          </Button>
          <Button 
            icon={<ClearOutlined />}
            onClick={handleClear}
            danger
          >
            清空
          </Button>

          <div style={{ width: 1, background: '#e2e8f0', margin: '0 8px' }} />

          <Tooltip title="全屏">
            <Button
              icon={<FullscreenOutlined />}
              onClick={handleFullscreen}
            />
          </Tooltip>
        </motion.div>

        {/* React Flow 画布 */}
        <div ref={reactFlowWrapper} style={{ height: '100%', width: '100%' }}>
          <ReactFlow
            nodes={nodes.map(node => ({
              ...node,
              selected: node.id === selectedNodeId,
            }))}
            edges={edges}
            onNodesChange={onNodesChange}
            onEdgesChange={onEdgesChange}
            onConnect={onConnect}
            onInit={setReactFlowInstance}
            onDrop={onDrop}
            onDragOver={onDragOver}
            onNodeClick={onNodeClick}
            onPaneClick={onPaneClick}
            nodeTypes={nodeTypes}
            connectionLineType={ConnectionLineType.SmoothStep}
            fitView
            attributionPosition="bottom-left"
            style={{
              background: 'linear-gradient(135deg, #f5f7fa 0%, #e4e8eb 100%)',
            }}
          >
            <Background 
              variant={BackgroundVariant.Dots} 
              gap={20} 
              size={1}
              color="#94a3b8"
            />
            <Controls 
              style={{
                background: 'rgba(255, 255, 255, 0.95)',
                borderRadius: 8,
                border: '1px solid #e2e8f0',
              }}
            />
            <MiniMap 
              nodeColor={(node) => {
                switch (node.type) {
                  case 'input': return '#3b82f6'
                  case 'output': return '#10b981'
                  case 'agent': return '#667eea'
                  case 'condition': return '#f59e0b'
                  case 'tool': return '#8b5cf6'
                  default: return '#94a3b8'
                }
              }}
              style={{
                background: 'rgba(255, 255, 255, 0.95)',
                borderRadius: 8,
                border: '1px solid #e2e8f0',
              }}
            />
          </ReactFlow>
        </div>
      </div>

      {/* 配置面板 */}
      {showConfigPanel && <NodeConfigPanel />}
    </div>
  )
}

// 包装 Provider
const WorkflowCanvasWrapper: React.FC<WorkflowCanvasProps> = (props) => {
  return (
    <ReactFlowProvider>
      <WorkflowCanvas {...props} />
    </ReactFlowProvider>
  )
}

export default WorkflowCanvasWrapper
