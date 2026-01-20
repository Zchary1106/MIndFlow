import { useEffect } from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuthStore } from '@/store/authStore'
import wsService from '@/services/websocket'
import { startTokenRefreshChecker } from '@/services/tokenService'
import { ErrorBoundary } from '@/components/Common'
import MainLayout from '@/components/Layout/MainLayout'
import Login from '@/pages/Login'
import Dashboard from '@/pages/Dashboard'
import DocumentList from '@/pages/Documents/DocumentList'
import DocumentUpload from '@/pages/Documents/DocumentUpload'
import QAChat from '@/pages/QA'
import QAHistory from '@/pages/QA/QAHistory'
import TaskList from '@/pages/Tasks/TaskList'
import TaskCreate from '@/pages/Tasks/TaskCreate'
import TaskDetail from '@/pages/Tasks/TaskDetail'
import Agents from '@/pages/Agents'
import AgentConfig from '@/pages/Agents/AgentConfig'
import Notifications from '@/pages/Notifications'
import Profile from '@/pages/Profile'
import Settings from '@/pages/Settings'
import KnowledgeGraph from '@/pages/KnowledgeGraph'
import MarkdownEditor from '@/pages/MarkdownEditor'
import WorkflowDesigner from '@/pages/Workflow'

// Protected route component
const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
  const { isAuthenticated, token } = useAuthStore()
  
  // 登录后自动连接 WebSocket 并启动 Token 刷新检查
  useEffect(() => {
    if (isAuthenticated && token) {
      // 开发模式且是 mock token 时跳过 WebSocket 连接
      const isDevToken = token.startsWith('dev-token-');
      if (!isDevToken) {
        wsService.connect(token)
      }
      
      // 启动 Token 自动刷新检查（仅非 dev token）
      if (!isDevToken) {
        const stopChecker = startTokenRefreshChecker()
        return () => {
          stopChecker()
        }
      }
    }
  }, [isAuthenticated, token])
  
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />
  }
  
  return <>{children}</>
}

function App() {
  return (
    <ErrorBoundary>
      <Routes>
        <Route path="/login" element={<Login />} />
        
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <MainLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<Dashboard />} />
          
          {/* Documents */}
          <Route path="documents" element={<DocumentList />} />
        <Route path="documents/upload" element={<DocumentUpload />} />
        
        {/* Q&A */}
        <Route path="qa" element={<QAChat />} />
        <Route path="qa/history" element={<QAHistory />} />
        
        {/* Tasks */}
        <Route path="tasks" element={<TaskList />} />
        <Route path="tasks/create" element={<TaskCreate />} />
        <Route path="tasks/:id" element={<TaskDetail />} />
        
        {/* AI Agents */}
        <Route path="agents" element={<Agents />} />
        <Route path="agents/config" element={<AgentConfig />} />
        
        {/* Notifications */}
        <Route path="notifications" element={<Notifications />} />
        
        {/* Profile & Settings */}
        <Route path="profile" element={<Profile />} />
        <Route path="settings" element={<Settings />} />
        
        {/* Knowledge & Tools */}
        <Route path="knowledge-graph" element={<KnowledgeGraph />} />
        <Route path="markdown-editor" element={<MarkdownEditor />} />
        
        {/* Workflow Designer */}
        <Route path="workflow" element={<WorkflowDesigner />} />
      </Route>
      
      {/* Catch all */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
    </ErrorBoundary>
  )
}

export default App
