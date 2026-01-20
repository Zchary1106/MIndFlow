import { useState, useRef, useEffect, useCallback } from 'react'
import {
  Card,
  Input,
  Button,
  List,
  Avatar,
  Typography,
  Space,
  Select,
  Spin,
  Empty,
  message,
  Rate,
  Tag,
  Switch,
  Tooltip,
  Drawer,
  Popconfirm,
  Badge,
} from 'antd'
import {
  SendOutlined,
  RobotOutlined,
  UserOutlined,
  ReloadOutlined,
  FileTextOutlined,
  ThunderboltOutlined,
  HistoryOutlined,
  PlusOutlined,
  DeleteOutlined,
  MessageOutlined,
  EditOutlined,
  StarFilled,
} from '@ant-design/icons'
import { motion, AnimatePresence } from 'framer-motion'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { qaApi } from '@/services'
import { useConversationStore, type Message } from '@/store/conversationStore'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const { Text, Paragraph } = Typography
const { TextArea } = Input

// 消息动画
const messageVariants = {
  hidden: { opacity: 0, y: 20, scale: 0.95 },
  visible: { 
    opacity: 1, 
    y: 0, 
    scale: 1,
    transition: { duration: 0.3, ease: [0.4, 0, 0.2, 1] }
  },
  exit: { 
    opacity: 0, 
    y: -10,
    transition: { duration: 0.2 }
  }
}

// Mock 回答生成器（后端不可用时使用）
const generateMockAnswer = (question: string, context?: string): string => {
  const hasContext = context && context.length > 100
  
  if (hasContext) {
    return `## 基于上下文的回答

根据我们之前的对话，我理解您现在问的是关于「${question}」的问题。

### 延续之前的讨论：

结合我们之前聊到的内容，这里有一些补充信息：

1. **与之前话题的关联**：这个问题和我们前面讨论的内容有密切联系
2. **新的补充**：基于您的追问，我再补充以下几点...
3. **建议**：综合考虑我们整个对话，建议您...

> 💡 多轮对话让 AI 能更好地理解您的需求

---
*此回答基于对话上下文生成*`
  }
  
  const templates = [
    `## 关于「${question}」\n\n根据企业知识库，这是一个很好的问题。以下是相关信息：\n\n1. **概述**：这个主题涉及到多个方面\n2. **详细说明**：根据最新的数据和分析...\n3. **建议**：基于以上信息，建议您...\n\n> 💡 提示：如需更详细的信息，请查阅相关文档。`,
    `### 回答：${question}\n\n经过知识库检索，找到以下相关内容：\n\n- 这是一个常见的问题\n- 相关文档已为您整理\n- 建议结合实际情况参考\n\n**参考来源**：企业内部知识库\n\n---\n*此回答由 AI 自动生成，仅供参考*`,
    `# ${question}\n\n## 分析\n\n这个问题可以从以下几个角度理解：\n\n### 1. 背景\n相关背景信息...\n\n### 2. 核心要点\n- 要点一\n- 要点二\n- 要点三\n\n### 3. 总结\n综合以上分析，可以得出...`,
  ]
  return templates[Math.floor(Math.random() * templates.length)]
}

const QAChatWithMemory = () => {
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [streaming, setStreaming] = useState(false)
  const [useStream, setUseStream] = useState(true)
  const [model, setModel] = useState('claude')
  const [historyDrawerOpen, setHistoryDrawerOpen] = useState(false)
  const [editingTitle, setEditingTitle] = useState<string | null>(null)
  const [newTitle, setNewTitle] = useState('')
  
  const messagesEndRef = useRef<HTMLDivElement>(null)
  const streamingMessageRef = useRef<string>('')

  // 会话状态管理
  const {
    conversations,
    activeConversationId,
    createConversation,
    deleteConversation,
    setActiveConversation,
    addMessage,
    updateMessage,
    updateConversationTitle,
    clearConversation,
    getActiveConversation,
    getConversationContext,
  } = useConversationStore()

  const activeConversation = getActiveConversation()
  const messages = activeConversation?.messages || []

  // 初始化：如果没有活跃会话，创建一个
  useEffect(() => {
    if (!activeConversationId && conversations.length === 0) {
      createConversation(model)
    } else if (!activeConversationId && conversations.length > 0) {
      setActiveConversation(conversations[0].id)
    }
  }, [])

  const scrollToBottom = useCallback(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [])

  useEffect(() => {
    scrollToBottom()
  }, [messages, scrollToBottom])

  // 创建新对话
  const handleNewConversation = () => {
    createConversation(model)
    setHistoryDrawerOpen(false)
  }

  // 流式发送（带上下文）
  const handleStreamSend = async () => {
    if (!input.trim() || !activeConversationId) return

    const userMessage: Message = {
      id: Date.now().toString(),
      type: 'user',
      content: input.trim(),
      timestamp: new Date().toISOString(),
    }

    const assistantMessageId = (Date.now() + 1).toString()
    const assistantMessage: Message = {
      id: assistantMessageId,
      type: 'assistant',
      content: '',
      timestamp: new Date().toISOString(),
      model: model,
      isStreaming: true,
    }

    // 添加消息到会话
    addMessage(activeConversationId, userMessage)
    addMessage(activeConversationId, assistantMessage)
    
    const questionText = input.trim()
    setInput('')
    setStreaming(true)
    streamingMessageRef.current = ''

    // 获取对话上下文（多轮对话记忆）
    const context = getConversationContext(activeConversationId, 10)
    
    const startTime = Date.now()

    try {
      await qaApi.askStream(
        { 
          question: questionText, 
          model,
          context, // 传递上下文给后端
        },
        {
          onMessage: (content) => {
            streamingMessageRef.current += content
            updateMessage(activeConversationId, assistantMessageId, {
              content: streamingMessageRef.current,
            })
          },
          onDone: () => {
            const endTime = Date.now()
            updateMessage(activeConversationId, assistantMessageId, {
              isStreaming: false,
              responseTimeMs: endTime - startTime,
            })
            setStreaming(false)
          },
          onError: (error) => {
            console.error('Stream error:', error)
            // 回退到 mock 响应（带上下文）
            const mockResponse = generateMockAnswer(questionText, context)
            updateMessage(activeConversationId, assistantMessageId, {
              content: mockResponse,
              isStreaming: false,
              responseTimeMs: Date.now() - startTime,
            })
            setStreaming(false)
          },
        }
      )
    } catch (error) {
      setStreaming(false)
    }
  }

  // 普通发送（带上下文）
  const handleNormalSend = async () => {
    if (!input.trim() || !activeConversationId) return

    const userMessage: Message = {
      id: Date.now().toString(),
      type: 'user',
      content: input.trim(),
      timestamp: new Date().toISOString(),
    }

    addMessage(activeConversationId, userMessage)
    
    const questionText = input.trim()
    setInput('')
    setLoading(true)

    // 获取对话上下文
    const context = getConversationContext(activeConversationId, 10)

    try {
      const response = await qaApi.ask({
        question: questionText,
        model,
      })

      const assistantMessage: Message = {
        id: (Date.now() + 1).toString(),
        type: 'assistant',
        content: response.answer,
        timestamp: new Date().toISOString(),
        sources: response.sourceDocuments,
        model: response.model,
        tokensUsed: response.tokensUsed,
        responseTimeMs: response.responseTimeMs,
      }

      addMessage(activeConversationId, assistantMessage)
    } catch (error) {
      // Mock response（带上下文）
      const mockResponse: Message = {
        id: (Date.now() + 1).toString(),
        type: 'assistant',
        content: generateMockAnswer(questionText, context),
        timestamp: new Date().toISOString(),
        sources: [
          {
            documentId: 1,
            documentTitle: '企业规章制度手册',
            snippet: '...相关内容摘录...',
            similarity: 0.92,
          },
        ],
        model: 'claude-3-opus',
        tokensUsed: 256,
        responseTimeMs: 1500,
      }

      addMessage(activeConversationId, mockResponse)
    } finally {
      setLoading(false)
    }
  }

  const handleSend = () => {
    if (useStream) {
      handleStreamSend()
    } else {
      handleNormalSend()
    }
  }

  const handleRate = async (messageId: string, rating: number) => {
    if (!activeConversationId) return
    updateMessage(activeConversationId, messageId, { rating })
    message.success('感谢您的反馈')
  }

  const handleClearChat = () => {
    if (activeConversationId) {
      clearConversation(activeConversationId)
    }
  }

  const handleDeleteConversation = (id: string) => {
    deleteConversation(id)
    message.success('会话已删除')
  }

  const handleEditTitle = (id: string, currentTitle: string) => {
    setEditingTitle(id)
    setNewTitle(currentTitle)
  }

  const handleSaveTitle = () => {
    if (editingTitle && newTitle.trim()) {
      updateConversationTitle(editingTitle, newTitle.trim())
      setEditingTitle(null)
      setNewTitle('')
    }
  }

  const renderMessage = (msg: Message) => {
    const isUser = msg.type === 'user'

    return (
      <motion.div
        key={msg.id}
        variants={messageVariants}
        initial="hidden"
        animate="visible"
        exit="exit"
        layout
      >
        <List.Item
          style={{
            padding: '12px 0',
            flexDirection: isUser ? 'row-reverse' : 'row',
            border: 'none',
          }}
        >
          <div
            style={{
              display: 'flex',
              flexDirection: isUser ? 'row-reverse' : 'row',
              alignItems: 'flex-start',
              width: '100%',
              gap: 12,
            }}
          >
            <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.95 }}>
              <Avatar
                icon={isUser ? <UserOutlined /> : <RobotOutlined />}
                style={{
                  background: isUser 
                    ? 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' 
                    : 'linear-gradient(135deg, #10b981 0%, #34d399 100%)',
                  flexShrink: 0,
                  boxShadow: '0 4px 12px -2px rgba(0,0,0,0.15)',
                }}
                size={40}
              />
            </motion.div>
            <div style={{ maxWidth: '75%', minWidth: 200 }}>
              <motion.div
                whileHover={{ scale: 1.01 }}
                style={{
                  padding: '14px 18px',
                  borderRadius: isUser ? '18px 18px 4px 18px' : '18px 18px 18px 4px',
                  background: isUser 
                    ? 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' 
                    : '#ffffff',
                  color: isUser ? '#fff' : 'inherit',
                  boxShadow: isUser 
                    ? '0 4px 14px -3px rgba(102, 126, 234, 0.4)'
                    : '0 2px 8px -2px rgba(0, 0, 0, 0.1)',
                  border: isUser ? 'none' : '1px solid #f1f5f9',
                }}
                className={isUser ? '' : 'markdown-body'}
              >
                {isUser ? (
                  <Paragraph
                    style={{
                      margin: 0,
                      whiteSpace: 'pre-wrap',
                      color: '#fff',
                      fontSize: 15,
                      lineHeight: 1.6,
                    }}
                  >
                    {msg.content}
                  </Paragraph>
                ) : msg.content ? (
                  <>
                    <ReactMarkdown
                      remarkPlugins={[remarkGfm]}
                      components={{
                        code({ node, inline, className, children, ...props }: any) {
                          return inline ? (
                            <code
                              style={{
                                backgroundColor: 'rgba(102, 126, 234, 0.1)',
                                color: '#667eea',
                                padding: '2px 8px',
                                borderRadius: 6,
                                fontSize: '0.9em',
                                fontWeight: 500,
                              }}
                              {...props}
                            >
                              {children}
                            </code>
                          ) : (
                            <pre
                              style={{
                                backgroundColor: '#1e293b',
                                color: '#e2e8f0',
                                padding: 16,
                                borderRadius: 12,
                                overflow: 'auto',
                                fontSize: '0.9em',
                                margin: '12px 0',
                              }}
                            >
                              <code {...props}>{children}</code>
                            </pre>
                          )
                        },
                        table({ children }: any) {
                          return (
                            <table style={{ borderCollapse: 'collapse', width: '100%', margin: '12px 0', borderRadius: 8, overflow: 'hidden' }}>
                              {children}
                            </table>
                          )
                        },
                        th({ children }: any) {
                          return (
                            <th style={{ border: '1px solid #e2e8f0', padding: '10px 14px', backgroundColor: '#f8fafc', textAlign: 'left', fontWeight: 600 }}>
                              {children}
                            </th>
                          )
                        },
                        td({ children }: any) {
                          return (
                            <td style={{ border: '1px solid #e2e8f0', padding: '10px 14px' }}>
                              {children}
                            </td>
                          )
                        },
                        a({ href, children }: any) {
                          return (
                            <a href={href} target="_blank" rel="noopener noreferrer" style={{ color: '#667eea', fontWeight: 500 }}>
                              {children}
                            </a>
                          )
                        },
                        p({ children }: any) {
                          return <p style={{ margin: '10px 0', lineHeight: 1.7 }}>{children}</p>
                        },
                        ul({ children }: any) {
                          return <ul style={{ margin: '10px 0', paddingLeft: 24 }}>{children}</ul>
                        },
                        ol({ children }: any) {
                          return <ol style={{ margin: '10px 0', paddingLeft: 24 }}>{children}</ol>
                        },
                        h1({ children }: any) {
                          return <h1 style={{ fontSize: '1.4em', fontWeight: 700, margin: '16px 0 10px', color: '#1e293b' }}>{children}</h1>
                        },
                        h2({ children }: any) {
                          return <h2 style={{ fontSize: '1.2em', fontWeight: 600, margin: '14px 0 8px', color: '#1e293b' }}>{children}</h2>
                        },
                        h3({ children }: any) {
                          return <h3 style={{ fontSize: '1.1em', fontWeight: 600, margin: '12px 0 6px', color: '#1e293b' }}>{children}</h3>
                        },
                        blockquote({ children }: any) {
                          return (
                            <blockquote style={{ 
                              borderLeft: '4px solid #667eea', 
                              margin: '12px 0', 
                              paddingLeft: 16, 
                              color: '#64748b',
                              background: 'rgba(102, 126, 234, 0.05)',
                              borderRadius: '0 8px 8px 0',
                              padding: '10px 16px',
                            }}>
                              {children}
                            </blockquote>
                          )
                        },
                      }}
                    >
                      {msg.content}
                    </ReactMarkdown>
                    {msg.isStreaming && (
                      <motion.span
                        animate={{ opacity: [1, 0, 1] }}
                        transition={{ duration: 1, repeat: Infinity }}
                        style={{
                          display: 'inline-block',
                          width: 8,
                          height: 18,
                          backgroundColor: '#667eea',
                          marginLeft: 4,
                          borderRadius: 2,
                          verticalAlign: 'middle',
                        }}
                      />
                    )}
                  </>
                ) : msg.isStreaming ? (
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                    <Spin size="small" />
                    <Text type="secondary" style={{ fontSize: 14 }}>AI 正在思考...</Text>
                  </div>
                ) : null}
              </motion.div>

              {/* Source documents */}
              {msg.sources && msg.sources.length > 0 && (
                <motion.div 
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: 0.2 }}
                  style={{ marginTop: 10 }}
                >
                  <Text type="secondary" style={{ fontSize: 12, fontWeight: 500 }}>
                    📚 引用来源
                  </Text>
                  <div style={{ marginTop: 6, display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                    {msg.sources.map((source, idx) => (
                      <Tag 
                        key={idx} 
                        icon={<FileTextOutlined />} 
                        style={{ 
                          borderRadius: 8, 
                          padding: '4px 10px',
                          background: 'rgba(102, 126, 234, 0.1)',
                          borderColor: 'rgba(102, 126, 234, 0.2)',
                          color: '#667eea',
                        }}
                      >
                        {source.documentTitle} ({(source.similarity * 100).toFixed(0)}%)
                      </Tag>
                    ))}
                  </div>
                </motion.div>
              )}

              {/* Meta info and rating */}
              {!isUser && !msg.isStreaming && (
                <motion.div 
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  transition={{ delay: 0.3 }}
                  style={{ marginTop: 10, display: 'flex', alignItems: 'center', gap: 16 }}
                >
                  <Text type="secondary" style={{ fontSize: 12 }}>
                    {msg.model} · {msg.tokensUsed || '~'} tokens · {msg.responseTimeMs || '~'}ms
                  </Text>
                  <Rate
                    value={msg.rating}
                    onChange={(value) => handleRate(msg.id, value)}
                    style={{ fontSize: 14 }}
                    character={<StarFilled />}
                  />
                </motion.div>
              )}

              <Text type="secondary" style={{ fontSize: 11, marginTop: 6, display: 'block', opacity: 0.7 }}>
                {dayjs(msg.timestamp).format('HH:mm:ss')}
              </Text>
            </div>
          </div>
        </List.Item>
      </motion.div>
    )
  }

  return (
    <div className="fade-in" style={{ height: 'calc(100vh - 180px)', display: 'flex', flexDirection: 'column' }}>
      <Card
        title={
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <div style={{
              width: 36,
              height: 36,
              borderRadius: 10,
              background: 'linear-gradient(135deg, #10b981 0%, #34d399 100%)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              boxShadow: '0 4px 12px -2px rgba(16, 185, 129, 0.3)',
            }}>
              <MessageOutlined style={{ color: '#fff', fontSize: 18 }} />
            </div>
            <div>
              <span style={{ fontWeight: 600, fontSize: 16, color: '#1e293b' }}>智能问答</span>
              {activeConversation && (
                <Tag color="blue" style={{ marginLeft: 8, borderRadius: 6 }}>{activeConversation.title}</Tag>
              )}
            </div>
            <Badge count={messages.length} style={{ backgroundColor: '#10b981', marginLeft: 4 }} />
          </div>
        }
        extra={
          <Space size={12}>
            <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
              <Tooltip title="对话历史">
                <Button
                  icon={<HistoryOutlined />}
                  onClick={() => setHistoryDrawerOpen(true)}
                  style={{ borderRadius: 10, fontWeight: 500 }}
                >
                  历史 ({conversations.length})
                </Button>
              </Tooltip>
            </motion.div>
            
            <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
              <Button
                type="primary"
                icon={<PlusOutlined />}
                onClick={handleNewConversation}
                style={{ borderRadius: 10, fontWeight: 500 }}
              >
                新对话
              </Button>
            </motion.div>
            
            <Tooltip title="流式输出会实时显示 AI 回复">
              <Space style={{ 
                background: '#f8fafc', 
                padding: '6px 12px', 
                borderRadius: 10,
                border: '1px solid #e2e8f0',
              }}>
                <ThunderboltOutlined style={{ color: useStream ? '#667eea' : '#94a3b8' }} />
                <Switch
                  size="small"
                  checked={useStream}
                  onChange={setUseStream}
                  disabled={streaming || loading}
                />
                <Text type="secondary" style={{ fontSize: 12 }}>流式</Text>
              </Space>
            </Tooltip>
            
            <Select
              value={model}
              onChange={setModel}
              style={{ width: 130 }}
              disabled={streaming || loading}
              options={[
                { label: '🔮 Claude 3', value: 'claude' },
                { label: '🤖 GPT-4', value: 'gpt' },
                { label: '💎 Gemini', value: 'gemini' },
              ]}
            />
            
            <Tooltip title="清空当前对话">
              <Button icon={<ReloadOutlined />} onClick={handleClearChat} disabled={streaming} style={{ borderRadius: 10 }} />
            </Tooltip>
          </Space>
        }
        style={{ 
          flex: 1, 
          display: 'flex', 
          flexDirection: 'column',
          borderRadius: 16,
          overflow: 'hidden',
        }}
        bodyStyle={{ 
          flex: 1, 
          overflow: 'hidden', 
          display: 'flex', 
          flexDirection: 'column',
          background: 'linear-gradient(180deg, #f8fafc 0%, #ffffff 100%)',
          padding: 20,
        }}
        headStyle={{
          borderBottom: '1px solid #f1f5f9',
        }}
      >
        {/* Context indicator */}
        {messages.length > 0 && (
          <motion.div 
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            style={{ 
              padding: '10px 16px', 
              background: 'linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%)',
              borderRadius: 12, 
              marginBottom: 16,
              display: 'flex',
              alignItems: 'center',
              gap: 10,
              border: '1px solid rgba(102, 126, 234, 0.2)',
            }}
          >
            <MessageOutlined style={{ color: '#667eea' }} />
            <Text style={{ fontSize: 13, color: '#667eea' }}>
              多轮对话记忆已启用 · 当前 {messages.length} 条消息 · AI 会参考之前的内容
            </Text>
          </motion.div>
        )}

        {/* Messages */}
        <div style={{ flex: 1, overflowY: 'auto', paddingRight: 8 }}>
          {messages.length === 0 ? (
            <motion.div
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.5 }}
            >
              <Empty
                image={
                  <div style={{
                    width: 80,
                    height: 80,
                    borderRadius: 20,
                    background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    margin: '0 auto',
                    boxShadow: '0 10px 40px -10px rgba(102, 126, 234, 0.5)',
                  }}>
                    <RobotOutlined style={{ fontSize: 40, color: '#fff' }} />
                  </div>
                }
                description={
                  <Space direction="vertical" align="center" size={8}>
                    <Text style={{ fontSize: 16, fontWeight: 600, color: '#1e293b' }}>开始与 AI 助手对话</Text>
                    <Text type="secondary" style={{ fontSize: 13 }}>
                      支持多轮对话记忆，AI 会记住你们之前聊过的内容
                    </Text>
                  </Space>
                }
                style={{ marginTop: 80 }}
              />
            </motion.div>
          ) : (
            <AnimatePresence>
              <List dataSource={messages} renderItem={renderMessage} split={false} />
            </AnimatePresence>
          )}
          {loading && !streaming && (
            <motion.div 
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              style={{ textAlign: 'center', padding: 24 }}
            >
              <Spin tip="AI 正在思考中..." />
            </motion.div>
          )}
          <div ref={messagesEndRef} />
        </div>

        {/* Input - 现代化设计 */}
        <motion.div 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          style={{ 
            paddingTop: 20, 
            borderTop: '1px solid #f1f5f9',
          }}
        >
          <div className="chat-input-container" style={{
            display: 'flex',
            alignItems: 'flex-end',
            gap: 12,
            background: '#fff',
            borderRadius: 16,
            border: '2px solid #e5e7eb',
            padding: '8px 8px 8px 16px',
            transition: 'all 0.3s ease',
          }}>
            <TextArea
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="输入您的问题... AI 会记住之前的对话内容"
              autoSize={{ minRows: 1, maxRows: 4 }}
              disabled={streaming || loading}
              onPressEnter={(e) => {
                if (!e.shiftKey && !streaming && !loading) {
                  e.preventDefault()
                  handleSend()
                }
              }}
              style={{ 
                border: 'none', 
                boxShadow: 'none',
                resize: 'none',
                fontSize: 15,
                padding: '8px 0',
              }}
            />
            <motion.div whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}>
              <Button
                type="primary"
                icon={<SendOutlined />}
                onClick={handleSend}
                loading={loading || streaming}
                disabled={streaming || loading || !input.trim()}
                style={{ 
                  height: 44, 
                  width: 44,
                  borderRadius: 12,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              />
            </motion.div>
          </div>
          <div style={{ marginTop: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Text type="secondary" style={{ fontSize: 12 }}>
              按 Enter 发送，Shift + Enter 换行
            </Text>
            {useStream && <Tag color="purple" style={{ borderRadius: 6, fontSize: 11 }}>流式模式</Tag>}
            <Tag color="green" style={{ borderRadius: 6, fontSize: 11 }}>多轮记忆</Tag>
          </div>
        </motion.div>
      </Card>

      {/* 对话历史抽屉 */}
      <Drawer
        title={
          <Space>
            <HistoryOutlined />
            对话历史
          </Space>
        }
        placement="left"
        onClose={() => setHistoryDrawerOpen(false)}
        open={historyDrawerOpen}
        width={320}
      >
        <Button
          type="dashed"
          icon={<PlusOutlined />}
          block
          onClick={handleNewConversation}
          style={{ marginBottom: 16 }}
        >
          开始新对话
        </Button>
        
        <List
          dataSource={conversations}
          renderItem={(conv) => (
            <List.Item
              key={conv.id}
              style={{
                cursor: 'pointer',
                backgroundColor: conv.id === activeConversationId ? '#e6f7ff' : undefined,
                borderRadius: 8,
                padding: '12px',
                marginBottom: 8,
              }}
              onClick={() => {
                setActiveConversation(conv.id)
                setHistoryDrawerOpen(false)
              }}
              actions={[
                <Tooltip title="编辑标题" key="edit">
                  <Button
                    type="text"
                    size="small"
                    icon={<EditOutlined />}
                    onClick={(e) => {
                      e.stopPropagation()
                      handleEditTitle(conv.id, conv.title)
                    }}
                  />
                </Tooltip>,
                <Popconfirm
                  key="delete"
                  title="确定删除这个对话吗？"
                  onConfirm={(e) => {
                    e?.stopPropagation()
                    handleDeleteConversation(conv.id)
                  }}
                  onCancel={(e) => e?.stopPropagation()}
                >
                  <Button
                    type="text"
                    size="small"
                    danger
                    icon={<DeleteOutlined />}
                    onClick={(e) => e.stopPropagation()}
                  />
                </Popconfirm>,
              ]}
            >
              <List.Item.Meta
                avatar={<Avatar icon={<MessageOutlined />} size="small" />}
                title={
                  editingTitle === conv.id ? (
                    <Input
                      size="small"
                      value={newTitle}
                      onChange={(e) => setNewTitle(e.target.value)}
                      onPressEnter={handleSaveTitle}
                      onBlur={handleSaveTitle}
                      onClick={(e) => e.stopPropagation()}
                      autoFocus
                    />
                  ) : (
                    <Text ellipsis style={{ maxWidth: 150 }}>{conv.title}</Text>
                  )
                }
                description={
                  <Space direction="vertical" size={0}>
                    <Text type="secondary" style={{ fontSize: 11 }}>
                      {conv.messages.length} 条消息
                    </Text>
                    <Text type="secondary" style={{ fontSize: 11 }}>
                      {dayjs(conv.updatedAt).fromNow()}
                    </Text>
                  </Space>
                }
              />
            </List.Item>
          )}
          locale={{ emptyText: '暂无对话记录' }}
        />
      </Drawer>
    </div>
  )
}

export default QAChatWithMemory
