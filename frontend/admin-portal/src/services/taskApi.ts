import request from './request'
import type { 
  Task, 
  TaskCreateRequest, 
  TaskExecution, 
  TaskStatistics, 
  ExecutionStatistics,
  PageResult 
} from '@/types'

export interface TaskQuery {
  pageNum?: number
  pageSize?: number
  name?: string
  type?: string
  status?: string
}

export interface ExecutionQuery {
  pageNum?: number
  pageSize?: number
  startTime?: string
  endTime?: string
}

export const taskApi = {
  /**
   * Get task list
   */
  getTasks: (params: TaskQuery): Promise<PageResult<Task>> => {
    return request.get('/tasks', { params })
  },

  /**
   * Get task by ID
   */
  getTaskById: (id: number): Promise<Task> => {
    return request.get(`/tasks/${id}`)
  },

  /**
   * Create task
   */
  createTask: (data: TaskCreateRequest): Promise<Task> => {
    return request.post('/tasks', data)
  },

  /**
   * Update task
   */
  updateTask: (id: number, data: Partial<TaskCreateRequest>): Promise<Task> => {
    return request.put(`/tasks/${id}`, data)
  },

  /**
   * Delete task
   */
  deleteTask: (id: number): Promise<void> => {
    return request.delete(`/tasks/${id}`)
  },

  /**
   * Pause task
   */
  pauseTask: (id: number): Promise<void> => {
    return request.post(`/tasks/${id}/pause`)
  },

  /**
   * Resume task
   */
  resumeTask: (id: number): Promise<void> => {
    return request.post(`/tasks/${id}/resume`)
  },

  /**
   * Trigger task execution
   */
  triggerTask: (id: number): Promise<void> => {
    return request.post(`/tasks/${id}/trigger`)
  },

  /**
   * Reschedule task
   */
  rescheduleTask: (id: number, cron: string): Promise<void> => {
    return request.post(`/tasks/${id}/reschedule`, null, { params: { cron } })
  },

  /**
   * Get task statistics
   */
  getStatistics: (): Promise<TaskStatistics> => {
    return request.get('/tasks/statistics')
  },

  /**
   * Get running tasks
   */
  getRunningTasks: (): Promise<Task[]> => {
    return request.get('/tasks/running')
  },

  /**
   * Get task executions
   */
  getTaskExecutions: (taskId: number, params: ExecutionQuery): Promise<PageResult<TaskExecution>> => {
    return request.get(`/tasks/${taskId}/executions`, { params })
  },

  /**
   * Get recent task executions
   */
  getRecentExecutions: (taskId: number, limit?: number): Promise<TaskExecution[]> => {
    return request.get(`/tasks/${taskId}/executions/recent`, { params: { limit: limit || 10 } })
  },

  /**
   * Get task execution statistics
   */
  getTaskExecutionStats: (taskId: number): Promise<{
    total: number
    success: number
    failed: number
    running: number
    successRate: number
    averageDuration: number
  }> => {
    return request.get(`/tasks/${taskId}/executions/stats`)
  },

  /**
   * Get execution by ID
   */
  getExecutionById: (id: number): Promise<TaskExecution> => {
    return request.get(`/executions/${id}`)
  },

  /**
   * Get running executions
   */
  getRunningExecutions: (): Promise<TaskExecution[]> => {
    return request.get('/executions/running')
  },

  /**
   * Get execution statistics
   */
  getExecutionStatistics: (startTime?: string): Promise<ExecutionStatistics> => {
    return request.get('/executions/statistics', { params: { startTime } })
  },

  /**
   * Cleanup old executions
   */
  cleanupExecutions: (daysToKeep?: number): Promise<number> => {
    return request.delete('/executions/cleanup', { params: { daysToKeep: daysToKeep || 30 } })
  },
}
