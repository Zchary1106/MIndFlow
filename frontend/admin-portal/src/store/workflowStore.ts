/**
 * 工作流状态管理
 * 使用 Zustand 管理工作流编辑器状态
 */

import { create } from 'zustand'
import { devtools, persist } from 'zustand/middleware'
import {
  Node,
  Edge,
  Connection,
  addEdge,
  applyNodeChanges,
  applyEdgeChanges,
  NodeChange,
  EdgeChange,
  MarkerType,
} from 'reactflow'
import type { Workflow, WorkflowNodeData } from '@/types/workflow'

interface WorkflowState {
  // 当前工作流
  currentWorkflow: Workflow | null
  
  // 画布节点和边
  nodes: Node<WorkflowNodeData>[]
  edges: Edge[]
  
  // 选中状态
  selectedNodeId: string | null
  selectedEdgeId: string | null
  
  // 编辑状态
  isDirty: boolean
  isRunning: boolean
  
  // 历史记录
  history: { nodes: Node<WorkflowNodeData>[]; edges: Edge[] }[]
  historyIndex: number
  
  // Actions
  setNodes: (nodes: Node<WorkflowNodeData>[]) => void
  setEdges: (edges: Edge[]) => void
  onNodesChange: (changes: NodeChange[]) => void
  onEdgesChange: (changes: EdgeChange[]) => void
  onConnect: (connection: Connection) => void
  
  addNode: (node: Node<WorkflowNodeData>) => void
  updateNode: (nodeId: string, data: Partial<WorkflowNodeData>) => void
  deleteNode: (nodeId: string) => void
  
  selectNode: (nodeId: string | null) => void
  selectEdge: (edgeId: string | null) => void
  
  setCurrentWorkflow: (workflow: Workflow | null) => void
  saveWorkflow: () => Workflow | null
  clearCanvas: () => void
  
  // 运行控制
  startRunning: () => void
  stopRunning: () => void
  
  // 历史操作
  undo: () => void
  redo: () => void
  pushHistory: () => void
}

const defaultEdgeStyle = {
  stroke: '#667eea',
  strokeWidth: 2,
}

const defaultMarkerEnd = {
  type: MarkerType.ArrowClosed,
  color: '#667eea',
}

export const useWorkflowStore = create<WorkflowState>()(
  devtools(
    persist(
      (set, get) => ({
        // 初始状态
        currentWorkflow: null,
        nodes: [],
        edges: [],
        selectedNodeId: null,
        selectedEdgeId: null,
        isDirty: false,
        isRunning: false,
        history: [],
        historyIndex: -1,

        // 设置节点
        setNodes: (nodes) => {
          set({ nodes, isDirty: true })
          get().pushHistory()
        },

        // 设置边
        setEdges: (edges) => {
          set({ edges, isDirty: true })
          get().pushHistory()
        },

        // 节点变化处理
        onNodesChange: (changes) => {
          set({
            nodes: applyNodeChanges(changes, get().nodes),
            isDirty: true,
          })
        },

        // 边变化处理
        onEdgesChange: (changes) => {
          set({
            edges: applyEdgeChanges(changes, get().edges),
            isDirty: true,
          })
        },

        // 连接处理
        onConnect: (connection) => {
          const newEdge = {
            ...connection,
            animated: true,
            style: defaultEdgeStyle,
            markerEnd: defaultMarkerEnd,
          }
          set({
            edges: addEdge(newEdge, get().edges),
            isDirty: true,
          })
          get().pushHistory()
        },

        // 添加节点
        addNode: (node) => {
          set({
            nodes: [...get().nodes, node],
            isDirty: true,
          })
          get().pushHistory()
        },

        // 更新节点数据
        updateNode: (nodeId, data) => {
          set({
            nodes: get().nodes.map((node) =>
              node.id === nodeId
                ? { ...node, data: { ...node.data, ...data } }
                : node
            ),
            isDirty: true,
          })
        },

        // 删除节点
        deleteNode: (nodeId) => {
          set({
            nodes: get().nodes.filter((node) => node.id !== nodeId),
            edges: get().edges.filter(
              (edge) => edge.source !== nodeId && edge.target !== nodeId
            ),
            selectedNodeId: get().selectedNodeId === nodeId ? null : get().selectedNodeId,
            isDirty: true,
          })
          get().pushHistory()
        },

        // 选中节点
        selectNode: (nodeId) => {
          set({ selectedNodeId: nodeId, selectedEdgeId: null })
        },

        // 选中边
        selectEdge: (edgeId) => {
          set({ selectedEdgeId: edgeId, selectedNodeId: null })
        },

        // 设置当前工作流
        setCurrentWorkflow: (workflow) => {
          if (workflow) {
            set({
              currentWorkflow: workflow,
              nodes: workflow.nodes as Node<WorkflowNodeData>[],
              edges: workflow.edges as Edge[],
              isDirty: false,
              history: [],
              historyIndex: -1,
            })
          } else {
            set({
              currentWorkflow: null,
              nodes: [],
              edges: [],
              isDirty: false,
            })
          }
        },

        // 保存工作流
        saveWorkflow: () => {
          const { currentWorkflow, nodes, edges } = get()
          if (!currentWorkflow) {
            // 创建新工作流
            const newWorkflow: Workflow = {
              id: `workflow_${Date.now()}`,
              name: '未命名工作流',
              description: '',
              nodes: nodes as any,
              edges: edges as any,
              status: 'draft',
              version: 1,
              createdAt: new Date().toISOString(),
              updatedAt: new Date().toISOString(),
            }
            set({ currentWorkflow: newWorkflow, isDirty: false })
            return newWorkflow
          } else {
            // 更新现有工作流
            const updatedWorkflow: Workflow = {
              ...currentWorkflow,
              nodes: nodes as any,
              edges: edges as any,
              version: currentWorkflow.version + 1,
              updatedAt: new Date().toISOString(),
            }
            set({ currentWorkflow: updatedWorkflow, isDirty: false })
            return updatedWorkflow
          }
        },

        // 清空画布
        clearCanvas: () => {
          set({
            nodes: [],
            edges: [],
            selectedNodeId: null,
            selectedEdgeId: null,
            isDirty: true,
          })
          get().pushHistory()
        },

        // 开始运行
        startRunning: () => {
          set({ isRunning: true })
        },

        // 停止运行
        stopRunning: () => {
          set({ isRunning: false })
        },

        // 撤销
        undo: () => {
          const { history, historyIndex } = get()
          if (historyIndex > 0) {
            const prevState = history[historyIndex - 1]
            set({
              nodes: prevState.nodes,
              edges: prevState.edges,
              historyIndex: historyIndex - 1,
              isDirty: true,
            })
          }
        },

        // 重做
        redo: () => {
          const { history, historyIndex } = get()
          if (historyIndex < history.length - 1) {
            const nextState = history[historyIndex + 1]
            set({
              nodes: nextState.nodes,
              edges: nextState.edges,
              historyIndex: historyIndex + 1,
              isDirty: true,
            })
          }
        },

        // 记录历史
        pushHistory: () => {
          const { nodes, edges, history, historyIndex } = get()
          const newHistory = history.slice(0, historyIndex + 1)
          newHistory.push({ nodes: [...nodes], edges: [...edges] })
          
          // 限制历史记录数量
          if (newHistory.length > 50) {
            newHistory.shift()
          }
          
          set({
            history: newHistory,
            historyIndex: newHistory.length - 1,
          })
        },
      }),
      {
        name: 'workflow-storage',
        partialize: (state) => ({
          currentWorkflow: state.currentWorkflow,
        }),
      }
    ),
    { name: 'WorkflowStore' }
  )
)

// 选择器
export const useSelectedNode = () => {
  const nodes = useWorkflowStore((state) => state.nodes)
  const selectedNodeId = useWorkflowStore((state) => state.selectedNodeId)
  return nodes.find((node) => node.id === selectedNodeId)
}

export const useCanUndo = () => {
  const historyIndex = useWorkflowStore((state) => state.historyIndex)
  return historyIndex > 0
}

export const useCanRedo = () => {
  const history = useWorkflowStore((state) => state.history)
  const historyIndex = useWorkflowStore((state) => state.historyIndex)
  return historyIndex < history.length - 1
}
