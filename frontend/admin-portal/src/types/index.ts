// API Response types
export interface ApiResponse<T = unknown> {
  code: number
  msg: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

// User types
export interface User {
  id: number
  username: string
  email: string
  phone: string
  role: 'USER' | 'ADMIN' | 'MANAGER'
  status: number
  avatar: string
  lastLoginTime: string
  createdAt: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  user: User
}

// Document types
export interface Document {
  id: number
  title: string
  fileName: string
  fileType: string
  fileSize: number
  path: string
  uploaderId: number
  uploaderName?: string
  vectorStatus: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  vectorId: string
  description: string
  tags: string
  downloadCount: number
  createdAt: string
  updatedAt: string
}

export interface DocumentUploadRequest {
  title: string
  description?: string
  tags?: string
  file: File
}

// Q&A types
export interface QAHistory {
  id: number
  userId: number
  question: string
  answer: string
  sourceDocuments: SourceDocument[]
  model: string
  tokensUsed: number
  responseTimeMs: number
  rating: number
  feedback: string
  createdAt: string
}

export interface SourceDocument {
  documentId: number
  documentTitle: string
  snippet: string
  similarity: number
}

export interface QARequest {
  question: string
  contextDocIds?: number[]
  model?: string
}

export interface QAResponse {
  answer: string
  sourceDocuments: SourceDocument[]
  model: string
  tokensUsed: number
  responseTimeMs: number
}

// Task types
export interface Task {
  id: number
  name: string
  description: string
  type: 'SCHEDULED' | 'WORKFLOW' | 'AI_AUTOMATION'
  status: 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED' | 'CANCELLED' | 'PAUSED'
  schedule: string
  config: string
  priority: number
  retryCount: number
  maxRetries: number
  creatorId: number
  creatorName?: string
  lastExecutionTime: string
  nextExecutionTime: string
  createdAt: string
  updatedAt: string
  jobKey?: string
  triggerKey?: string
  scheduled?: boolean
  executionCount?: number
  successCount?: number
  failedCount?: number
}

export interface TaskExecution {
  id: number
  taskId: number
  taskName?: string
  status: 'RUNNING' | 'SUCCESS' | 'FAILED'
  startTime: string
  endTime: string
  durationMs: number
  result: string
  errorMessage: string
  executorInstance: string
  createdAt: string
  durationFormatted?: string
}

export interface TaskCreateRequest {
  name: string
  description?: string
  type: string
  schedule?: string
  config?: string
  priority?: number
  maxRetries?: number
}

export interface TaskStatistics {
  total: number
  pending: number
  running: number
  success: number
  failed: number
  paused: number
}

export interface ExecutionStatistics {
  total: number
  success_count: number
  failed_count: number
  avg_duration: number
}

// Dashboard types
export interface DashboardStats {
  documentCount: number
  qaCount: number
  taskCount: number
  userCount: number
  recentQA: QAHistory[]
  recentTasks: Task[]
  taskStats: TaskStatistics
}
