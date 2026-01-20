/**
 * Mock Data Service
 * 开发模式下，后端不可用时提供模拟数据
 */

import type { Document, Task, QAHistory } from '@/types';

// 是否为开发模式
export const isDev = import.meta.env.DEV;

// 检查是否使用 mock token（演示模式）
export const isDevToken = (): boolean => {
  const token = localStorage.getItem('auth-storage');
  if (!token) return false;
  try {
    const parsed = JSON.parse(token);
    return parsed?.state?.token?.startsWith('dev-token-') || false;
  } catch {
    return false;
  }
};

// 是否应该使用 mock 数据
export const shouldUseMock = (): boolean => isDev && isDevToken();

// ==================== Mock Documents ====================
export const mockDocuments: Document[] = [
  {
    id: 1,
    title: 'MindFlow 使用手册',
    fileName: 'mindflow-manual.pdf',
    fileType: 'pdf',
    fileSize: 2048576,
    filePath: '/docs/ai-platform-manual.pdf',
    status: 'COMPLETED',
    chunkCount: 45,
    vectorized: true,
    uploadedBy: 1,
    createdAt: '2025-12-10T10:00:00Z',
    updatedAt: '2025-12-10T10:30:00Z',
  },
  {
    id: 2,
    title: '技术架构设计文档',
    fileName: 'tech-architecture.docx',
    fileType: 'docx',
    fileSize: 1536000,
    filePath: '/docs/tech-architecture.docx',
    status: 'COMPLETED',
    chunkCount: 32,
    vectorized: true,
    uploadedBy: 1,
    createdAt: '2025-12-09T14:00:00Z',
    updatedAt: '2025-12-09T14:45:00Z',
  },
  {
    id: 3,
    title: '产品需求规格说明',
    fileName: 'product-requirements.pdf',
    fileType: 'pdf',
    fileSize: 3072000,
    filePath: '/docs/product-requirements.pdf',
    status: 'PROCESSING',
    chunkCount: 0,
    vectorized: false,
    uploadedBy: 1,
    createdAt: '2025-12-11T09:00:00Z',
    updatedAt: '2025-12-11T09:00:00Z',
  },
  {
    id: 4,
    title: 'API接口文档',
    fileName: 'api-docs.md',
    fileType: 'md',
    fileSize: 512000,
    filePath: '/docs/api-docs.md',
    status: 'COMPLETED',
    chunkCount: 28,
    vectorized: true,
    uploadedBy: 1,
    createdAt: '2025-12-08T16:00:00Z',
    updatedAt: '2025-12-08T16:20:00Z',
  },
  {
    id: 5,
    title: '员工培训材料',
    fileName: 'training-materials.pptx',
    fileType: 'pptx',
    fileSize: 5120000,
    filePath: '/docs/training-materials.pptx',
    status: 'FAILED',
    chunkCount: 0,
    vectorized: false,
    uploadedBy: 1,
    createdAt: '2025-12-07T11:00:00Z',
    updatedAt: '2025-12-07T11:05:00Z',
  },
];

// ==================== Mock Tasks ====================
export const mockTasks: Task[] = [
  {
    id: 1,
    name: '每日数据同步',
    description: '从外部系统同步最新数据到知识库',
    type: 'DATA_SYNC',
    cronExpression: '0 0 2 * * ?',
    status: 'RUNNING',
    priority: 'HIGH',
    retryCount: 3,
    timeout: 3600,
    config: { source: 'external-api', target: 'knowledge-base' },
    lastRunTime: '2025-12-12T02:00:00Z',
    nextRunTime: '2025-12-13T02:00:00Z',
    createdBy: 1,
    createdAt: '2025-12-01T10:00:00Z',
    updatedAt: '2025-12-12T02:00:00Z',
  },
  {
    id: 2,
    name: '文档向量化处理',
    description: '将新上传的文档进行向量化处理',
    type: 'DOCUMENT_PROCESS',
    cronExpression: '0 */30 * * * ?',
    status: 'RUNNING',
    priority: 'MEDIUM',
    retryCount: 2,
    timeout: 1800,
    config: { batchSize: 10 },
    lastRunTime: '2025-12-12T10:30:00Z',
    nextRunTime: '2025-12-12T11:00:00Z',
    createdBy: 1,
    createdAt: '2025-12-01T10:00:00Z',
    updatedAt: '2025-12-12T10:30:00Z',
  },
  {
    id: 3,
    name: '系统健康检查',
    description: '检查各服务健康状态并发送报告',
    type: 'AI_ANALYSIS',
    cronExpression: '0 0 */6 * * ?',
    status: 'PAUSED',
    priority: 'LOW',
    retryCount: 1,
    timeout: 600,
    config: { services: ['gateway', 'knowledge', 'task'] },
    lastRunTime: '2025-12-12T06:00:00Z',
    nextRunTime: null,
    createdBy: 1,
    createdAt: '2025-12-05T14:00:00Z',
    updatedAt: '2025-12-12T08:00:00Z',
  },
  {
    id: 4,
    name: '周报自动生成',
    description: '每周一自动生成上周工作报告',
    type: 'REPORT_GENERATE',
    cronExpression: '0 0 9 ? * MON',
    status: 'RUNNING',
    priority: 'MEDIUM',
    retryCount: 2,
    timeout: 1200,
    config: { format: 'pdf', recipients: ['admin@example.com'] },
    lastRunTime: '2025-12-09T09:00:00Z',
    nextRunTime: '2025-12-16T09:00:00Z',
    createdBy: 1,
    createdAt: '2025-12-01T10:00:00Z',
    updatedAt: '2025-12-09T09:00:00Z',
  },
];

// ==================== Mock QA History ====================
export const mockQAHistory: QAHistory[] = [
  {
    id: 1,
    sessionId: 'session-001',
    question: 'MindFlow 有哪些主要功能？',
    answer: 'MindFlow 主要包含以下功能：\n\n1. **智能问答**：基于知识库的智能问答系统\n2. **文档管理**：支持多种格式文档的上传和管理\n3. **任务调度**：灵活的定时任务配置\n4. **AI Agent**：可配置的智能代理\n\n这些功能可以帮助提升工作效率。',
    sources: ['mindflow-manual.pdf', 'tech-architecture.docx'],
    confidence: 0.95,
    responseTime: 1200,
    feedback: 1,
    userId: 1,
    createdAt: '2025-12-12T09:30:00Z',
  },
  {
    id: 2,
    sessionId: 'session-001',
    question: '如何上传文档到知识库？',
    answer: '上传文档到知识库的步骤如下：\n\n1. 进入"文档管理"页面\n2. 点击"上传文档"按钮\n3. 选择要上传的文件（支持 PDF、Word、Markdown 等格式）\n4. 填写文档标题和描述\n5. 点击确认上传\n\n系统会自动进行文档解析和向量化处理。',
    sources: ['ai-platform-manual.pdf'],
    confidence: 0.92,
    responseTime: 980,
    feedback: 1,
    userId: 1,
    createdAt: '2025-12-12T09:35:00Z',
  },
  {
    id: 3,
    sessionId: 'session-002',
    question: '系统支持哪些文件格式？',
    answer: '系统目前支持以下文件格式：\n\n- **文档类**：PDF、Word (.doc/.docx)、Markdown (.md)\n- **表格类**：Excel (.xls/.xlsx)\n- **演示类**：PowerPoint (.ppt/.pptx)\n- **文本类**：TXT、JSON\n\n建议使用 PDF 格式以获得最佳解析效果。',
    sources: ['api-docs.md'],
    confidence: 0.88,
    responseTime: 850,
    feedback: null,
    userId: 1,
    createdAt: '2025-12-11T14:20:00Z',
  },
];

// ==================== Mock Dashboard Stats ====================
export const mockDashboardStats = {
  documentCount: 156,
  documentGrowth: 12.5,
  qaCount: 1284,
  qaGrowth: 23.8,
  taskCount: 24,
  activeTaskCount: 18,
  agentCount: 8,
  activeAgentCount: 5,
  storageUsed: 2.4, // GB
  storageTotal: 10, // GB
  recentQuestions: [
    { question: '如何配置系统参数？', time: '10分钟前', user: 'admin' },
    { question: '文档处理失败怎么办？', time: '25分钟前', user: 'user1' },
    { question: 'API调用限制是多少？', time: '1小时前', user: 'admin' },
    { question: '如何导出问答记录？', time: '2小时前', user: 'user2' },
  ],
  systemStatus: {
    gateway: 'healthy',
    knowledge: 'healthy',
    task: 'healthy',
    ai: 'healthy',
  },
};

// ==================== Mock API Wrapper ====================

/**
 * 包装 API 调用，失败时返回 mock 数据
 * @param apiCall 真实的 API 调用
 * @param mockData mock 数据
 * @param mockDelay 模拟延迟（毫秒）
 */
export async function withMockFallback<T>(
  apiCall: () => Promise<T>,
  mockData: T,
  mockDelay: number = 300
): Promise<T> {
  // 如果已经在演示模式，直接返回 mock 数据
  if (shouldUseMock()) {
    await new Promise(resolve => setTimeout(resolve, mockDelay));
    console.log('🎭 [MOCK] 使用模拟数据');
    return mockData;
  }
  
  // 尝试真实 API
  try {
    return await apiCall();
  } catch (error) {
    // 开发模式下，API 失败时 fallback 到 mock
    if (isDev) {
      console.warn('⚠️ [DEV] API 调用失败，使用模拟数据:', error);
      await new Promise(resolve => setTimeout(resolve, mockDelay));
      return mockData;
    }
    throw error;
  }
}

/**
 * 模拟分页数据
 */
export function mockPaginate<T>(
  data: T[],
  pageNum: number = 1,
  pageSize: number = 10
): { list: T[]; total: number; pageNum: number; pageSize: number } {
  const start = (pageNum - 1) * pageSize;
  const end = start + pageSize;
  return {
    list: data.slice(start, end),
    total: data.length,
    pageNum,
    pageSize,
  };
}
