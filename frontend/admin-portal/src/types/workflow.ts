/**
 * Workflow Builder 类型定义
 * 可视化 Agent 编排系统
 */

import { Node } from 'reactflow'

// ==================== 节点类型 ====================

export type WorkflowNodeType = 
  | 'input'       // 输入节点
  | 'output'      // 输出节点
  | 'agent'       // AI Agent 节点
  | 'tool'        // 工具节点
  | 'condition'   // 条件分支节点
  | 'loop'        // 循环节点
  | 'parallel'    // 并行节点
  | 'merge'       // 合并节点
  | 'knowledge'   // 知识库检索节点
  | 'http'        // HTTP 请求节点
  | 'code'        // 代码执行节点
  | 'template'    // 模板节点

// ==================== 节点数据 ====================

// 基础节点数据
export interface BaseNodeData {
  label: string
  description?: string
  icon?: string
}

// 输入节点数据
export interface InputNodeData extends BaseNodeData {
  inputType: 'text' | 'file' | 'webhook' | 'schedule'
  placeholder?: string
  defaultValue?: string
  required?: boolean
}

// 输出节点数据
export interface OutputNodeData extends BaseNodeData {
  outputType: 'text' | 'file' | 'notification' | 'webhook'
  format?: string
}

// Agent 节点数据
export interface AgentNodeData extends BaseNodeData {
  agentId?: string
  agentName?: string
  model?: 'gpt-4' | 'gpt-3.5-turbo' | 'claude-3' | 'gemini-pro' | 'custom'
  systemPrompt?: string
  temperature?: number
  maxTokens?: number
}

// 工具节点数据
export interface ToolNodeData extends BaseNodeData {
  toolType: 'search' | 'calculator' | 'weather' | 'translate' | 'custom'
  config?: Record<string, any>
}

// 条件节点数据
export interface ConditionNodeData extends BaseNodeData {
  operator?: 'equals' | 'not_equals' | 'contains' | 'greater_than' | 'less_than' | 'is_empty' | 'not_empty' | 'regex'
  conditions: {
    id: string
    expression: string
    label: string
  }[]
  defaultBranch?: string
}

// 知识库节点数据
export interface KnowledgeNodeData extends BaseNodeData {
  knowledgeBaseId?: string
  knowledgeBaseName?: string
  topK?: number
  threshold?: number
}

// HTTP 节点数据
export interface HttpNodeData extends BaseNodeData {
  method: 'GET' | 'POST' | 'PUT' | 'DELETE'
  url: string
  headers?: Record<string, string>
  body?: string
}

// 代码节点数据
export interface CodeNodeData extends BaseNodeData {
  language: 'javascript' | 'python'
  code: string
}

// 模板节点数据
export interface TemplateNodeData extends BaseNodeData {
  template: string
  variables?: string[]
}

// 节点数据联合类型
export type WorkflowNodeData = 
  | InputNodeData
  | OutputNodeData
  | AgentNodeData
  | ToolNodeData
  | ConditionNodeData
  | KnowledgeNodeData
  | HttpNodeData
  | CodeNodeData
  | TemplateNodeData
  | BaseNodeData

// ==================== 工作流节点 ====================

export interface WorkflowNode extends Node<WorkflowNodeData> {
  type: WorkflowNodeType
}

// ==================== 工作流边 ====================

export interface WorkflowEdge {
  id: string
  source: string
  target: string
  sourceHandle?: string
  targetHandle?: string
  animated?: boolean
  label?: string
  condition?: string  // 条件分支的条件
  style?: Record<string, any>
  markerEnd?: any
}

// ==================== 工作流定义 ====================

export interface Workflow {
  id: string
  name: string
  description?: string
  icon?: string
  nodes: WorkflowNode[]
  edges: WorkflowEdge[]
  variables?: Record<string, any>  // 全局变量
  status: 'draft' | 'published' | 'archived'
  version: number
  creatorId?: number
  creatorName?: string
  createdAt: string
  updatedAt: string
}

// ==================== 工作流执行 ====================

export type ExecutionStatus = 'pending' | 'running' | 'success' | 'failed' | 'cancelled'

export interface NodeExecutionResult {
  nodeId: string
  status: ExecutionStatus
  input?: any
  output?: any
  error?: string
  startTime: string
  endTime?: string
  duration?: number
}

export interface WorkflowExecution {
  id: string
  workflowId: string
  workflowName: string
  status: ExecutionStatus
  input?: any
  output?: any
  nodeResults: NodeExecutionResult[]
  startTime: string
  endTime?: string
  duration?: number
  error?: string
}

// ==================== 节点模板 ====================

export interface NodeTemplate {
  type: WorkflowNodeType
  label: string
  description: string
  icon: string
  color: string
  category: 'input' | 'output' | 'ai' | 'logic' | 'integration' | 'utility'
  defaultData: Partial<WorkflowNodeData>
}

// 预定义节点模板
export const NODE_TEMPLATES: NodeTemplate[] = [
  // 输入输出
  {
    type: 'input',
    label: '输入',
    description: '工作流的起始点，接收用户输入或触发器',
    icon: '📥',
    color: '#10b981',
    category: 'input',
    defaultData: {
      label: '开始',
      inputType: 'text',
    } as InputNodeData,
  },
  {
    type: 'output',
    label: '输出',
    description: '工作流的结束点，返回最终结果',
    icon: '📤',
    color: '#f59e0b',
    category: 'output',
    defaultData: {
      label: '结束',
      outputType: 'text',
    } as OutputNodeData,
  },
  // AI 节点
  {
    type: 'agent',
    label: 'AI Agent',
    description: '调用 AI 模型进行智能处理',
    icon: '🤖',
    color: '#667eea',
    category: 'ai',
    defaultData: {
      label: 'AI Agent',
      model: 'gpt-4',
      temperature: 0.7,
      maxTokens: 2048,
    } as AgentNodeData,
  },
  {
    type: 'knowledge',
    label: '知识库检索',
    description: '从知识库中检索相关信息',
    icon: '📚',
    color: '#8b5cf6',
    category: 'ai',
    defaultData: {
      label: '知识库检索',
      topK: 5,
      threshold: 0.7,
    } as KnowledgeNodeData,
  },
  // 逻辑节点
  {
    type: 'condition',
    label: '条件分支',
    description: '根据条件选择不同的执行路径',
    icon: '🔀',
    color: '#ec4899',
    category: 'logic',
    defaultData: {
      label: '条件分支',
      conditions: [],
    } as ConditionNodeData,
  },
  // 集成节点
  {
    type: 'http',
    label: 'HTTP 请求',
    description: '发送 HTTP 请求到外部 API',
    icon: '🌐',
    color: '#06b6d4',
    category: 'integration',
    defaultData: {
      label: 'HTTP 请求',
      method: 'GET',
      url: '',
    } as HttpNodeData,
  },
  // 工具节点
  {
    type: 'code',
    label: '代码执行',
    description: '执行自定义代码逻辑',
    icon: '💻',
    color: '#84cc16',
    category: 'utility',
    defaultData: {
      label: '代码执行',
      language: 'javascript',
      code: '// 在这里编写代码\nreturn input;',
    } as CodeNodeData,
  },
  {
    type: 'template',
    label: '文本模板',
    description: '使用模板生成文本',
    icon: '📝',
    color: '#f97316',
    category: 'utility',
    defaultData: {
      label: '文本模板',
      template: '{{input}}',
    } as TemplateNodeData,
  },
]

// 节点分类
export const NODE_CATEGORIES = [
  { key: 'input', label: '输入/输出', icon: '📥' },
  { key: 'ai', label: 'AI 能力', icon: '🤖' },
  { key: 'logic', label: '逻辑控制', icon: '🔀' },
  { key: 'integration', label: '集成', icon: '🔗' },
  { key: 'utility', label: '工具', icon: '🔧' },
]
