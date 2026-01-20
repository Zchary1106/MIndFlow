import request from './request';

// Agent 类型
export interface AgentInfo {
  id: string;
  name: string;
  type: string;
  typeName: string;
  description: string;
  capabilities: string[];
  status: string;
  statusName?: string;
}

// Agent 类型定义
export interface AgentType {
  code: string;
  name: string;
  description: string;
}

// 思考步骤
export interface ThoughtStep {
  step: number;
  thought: string;
  action: string;
  actionInput: string;
  observation: string;
  timestamp: number;
}

// 工具使用记录
export interface ToolUsage {
  toolName: string;
  input: string;
  output: string;
  success: boolean;
  duration: number;
}

// Token 使用统计
export interface TokenUsage {
  promptTokens: number;
  completionTokens: number;
  totalTokens: number;
}

// Agent 执行结果
export interface AgentResult {
  taskId: string;
  success: boolean;
  output: string;
  data?: any;
  error?: string;
  status: string;
  thoughtProcess: ThoughtStep[];
  toolUsages: ToolUsage[];
  tokenUsage?: TokenUsage;
  executionTime: number;
  iterations: number;
  metadata?: Record<string, any>;
}

// 任务请求
export interface AgentTaskRequest {
  input: string;
  agentType?: string;
  userId?: number;
  params?: Record<string, any>;
}

// 对话消息
export interface ChatMessage {
  role: 'user' | 'assistant' | 'system';
  content: string;
  timestamp: number;
}

// 对话请求
export interface ChatRequest {
  message: string;
  userId?: number;
  sessionId?: string;
  history?: ChatMessage[];
}

// 运行中的任务
export interface RunningTask {
  taskId: string;
  input: string;
  agentType: string;
  createdAt: number;
}

/**
 * 执行 Agent 任务
 */
export function executeAgentTask(data: AgentTaskRequest) {
  return request.post<AgentResult>('/api/agent/execute', data);
}

/**
 * 异步执行 Agent 任务
 */
export function executeAgentTaskAsync(data: AgentTaskRequest) {
  return request.post<{ taskId: string }>('/api/agent/execute/async', data);
}

/**
 * 智能对话
 */
export function agentChat(data: ChatRequest) {
  return request.post<AgentResult>('/api/agent/chat', data);
}

/**
 * 获取所有 Agent 列表
 */
export function getAgentList() {
  return request.get<AgentInfo[]>('/api/agent/list');
}

/**
 * 获取 Agent 详情
 */
export function getAgentDetail(agentType: string) {
  return request.get<AgentInfo>(`/api/agent/${agentType}`);
}

/**
 * 获取 Agent 类型列表
 */
export function getAgentTypes() {
  return request.get<AgentType[]>('/api/agent/types');
}

/**
 * 停止任务
 */
export function stopAgentTask(taskId: string) {
  return request.post<boolean>(`/api/agent/task/${taskId}/stop`);
}

/**
 * 获取运行中的任务
 */
export function getRunningTasks() {
  return request.get<RunningTask[]>('/api/agent/tasks/running');
}

// 自定义 Agent 配置
export interface CustomAgentConfig {
  id?: number;
  name: string;
  description: string;
  type: string;
  systemPrompt: string;
  temperature: number;
  maxTokens: number;
  tools: string[];
  knowledgeBaseIds: number[];
  welcomeMessage?: string;
  icon?: string;
  color?: string;
  isPublic: boolean;
  status: 'active' | 'inactive';
  createdAt?: string;
  updatedAt?: string;
}

/**
 * 获取自定义 Agent 列表
 */
export function getCustomAgents() {
  return request.get<CustomAgentConfig[]>('/api/agent/custom/list');
}

/**
 * 创建自定义 Agent
 */
export function createCustomAgent(data: CustomAgentConfig) {
  return request.post<CustomAgentConfig>('/api/agent/custom', data);
}

/**
 * 更新自定义 Agent
 */
export function updateCustomAgent(id: number, data: Partial<CustomAgentConfig>) {
  return request.put<CustomAgentConfig>(`/api/agent/custom/${id}`, data);
}

/**
 * 删除自定义 Agent
 */
export function deleteCustomAgent(id: number) {
  return request.delete<boolean>(`/api/agent/custom/${id}`);
}

/**
 * 发布/取消发布自定义 Agent
 */
export function publishCustomAgent(id: number, isPublic: boolean) {
  return request.post<boolean>(`/api/agent/custom/${id}/publish`, null, {
    params: { isPublic }
  });
}

/**
 * 获取可用工具列表
 */
export function getAvailableTools() {
  return request.get<{ name: string; description: string }[]>('/api/agent/tools');
}
