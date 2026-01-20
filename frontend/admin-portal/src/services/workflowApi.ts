/**
 * 工作流 API 服务
 */

import request from './request'
import type { Workflow } from '@/types/workflow'

export interface WorkflowVO {
  id: number
  name: string
  description?: string
  icon?: string
  nodes: string
  edges: string
  variables?: string
  status: 'draft' | 'published' | 'archived'
  version: number
  creatorId: number
  creatorName?: string
  lastRunAt?: string
  runCount: number
  createTime: string
  updateTime: string
}

export interface WorkflowExecutionVO {
  id: number
  workflowId: number
  workflowName: string
  status: 'pending' | 'running' | 'completed' | 'failed' | 'cancelled'
  inputData?: string
  outputData?: string
  logs?: string
  errorMessage?: string
  startedAt?: string
  finishedAt?: string
  duration?: number
  executorId: number
  executorName?: string
  triggerType: 'manual' | 'webhook' | 'schedule'
  createTime: string
}

export interface WorkflowDTO {
  id?: number
  name: string
  description?: string
  icon?: string
  nodes: string
  edges: string
  variables?: string
  status?: string
}

export interface WorkflowExecuteDTO {
  inputData?: string
  triggerType?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/**
 * 创建工作流
 */
export function createWorkflow(data: WorkflowDTO) {
  return request.post<WorkflowVO>('/api/workflows', data)
}

/**
 * 更新工作流
 */
export function updateWorkflow(id: number, data: WorkflowDTO) {
  return request.put<WorkflowVO>(`/api/workflows/${id}`, data)
}

/**
 * 获取工作流详情
 */
export function getWorkflow(id: number) {
  return request.get<WorkflowVO>(`/api/workflows/${id}`)
}

/**
 * 分页查询工作流列表
 */
export function getWorkflowList(params: {
  pageNum?: number
  pageSize?: number
  keyword?: string
  status?: string
  onlyMine?: boolean
}) {
  return request.get<PageResult<WorkflowVO>>('/api/workflows', { params })
}

/**
 * 删除工作流
 */
export function deleteWorkflow(id: number) {
  return request.delete(`/api/workflows/${id}`)
}

/**
 * 发布工作流
 */
export function publishWorkflow(id: number) {
  return request.post<WorkflowVO>(`/api/workflows/${id}/publish`)
}

/**
 * 归档工作流
 */
export function archiveWorkflow(id: number) {
  return request.post<WorkflowVO>(`/api/workflows/${id}/archive`)
}

/**
 * 执行工作流
 */
export function executeWorkflow(id: number, data?: WorkflowExecuteDTO) {
  return request.post<WorkflowExecutionVO>(`/api/workflows/${id}/execute`, data || {})
}

/**
 * 获取执行记录详情
 */
export function getExecution(executionId: number) {
  return request.get<WorkflowExecutionVO>(`/api/workflows/executions/${executionId}`)
}

/**
 * 获取工作流执行记录列表
 */
export function getExecutionList(workflowId: number, params?: {
  pageNum?: number
  pageSize?: number
}) {
  return request.get<PageResult<WorkflowExecutionVO>>(`/api/workflows/${workflowId}/executions`, { params })
}

/**
 * 复制工作流
 */
export function copyWorkflow(id: number) {
  return request.post<WorkflowVO>(`/api/workflows/${id}/copy`)
}

/**
 * 将后端数据转换为前端 Workflow 类型
 */
export function parseWorkflow(vo: WorkflowVO): Partial<Workflow> {
  return {
    id: String(vo.id),
    name: vo.name,
    description: vo.description,
    icon: vo.icon,
    nodes: vo.nodes ? JSON.parse(vo.nodes) : [],
    edges: vo.edges ? JSON.parse(vo.edges) : [],
    variables: vo.variables ? JSON.parse(vo.variables) : {},
    status: vo.status,
    version: vo.version,
    creatorId: vo.creatorId,
    createdAt: vo.createTime,
    updatedAt: vo.updateTime,
  }
}

/**
 * 将前端 Workflow 转换为后端 DTO
 */
export function serializeWorkflow(workflow: Partial<Workflow>): WorkflowDTO {
  return {
    id: workflow.id ? Number(workflow.id) : undefined,
    name: workflow.name || '未命名工作流',
    description: workflow.description,
    icon: workflow.icon,
    nodes: JSON.stringify(workflow.nodes || []),
    edges: JSON.stringify(workflow.edges || []),
    variables: workflow.variables ? JSON.stringify(workflow.variables) : undefined,
    status: workflow.status,
  }
}
