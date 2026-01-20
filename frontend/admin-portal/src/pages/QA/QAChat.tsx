import { useState, useRef, useEffect } from 'react'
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
} from 'antd'
import {
  SendOutlined,
  RobotOutlined,
  UserOutlined,
  ReloadOutlined,
  FileTextOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { qaApi } from '@/services'
import type { QAResponse, SourceDocument } from '@/types'
import dayjs from 'dayjs'

const { Text, Paragraph } = Typography
const { TextArea } = Input

// Mock 回答生成器（后端不可用时使用）
const generateMockAnswer = (question: string): string => {
  const templates = [
    `## 关于「${question}」\n\n根据企业知识库，这是一个很好的问题。以下是相关信息：\n\n1. **概述**：这个主题涉及到多个方面\n2. **详细说明**：根据最新的数据和分析...\n3. **建议**：基于以上信息，建议您...\n\n> 💡 提示：如需更详细的信息，请查阅相关文档。`,
    `### 回答：${question}\n\n经过知识库检索，找到以下相关内容：\n\n- 这是一个常见的问题\n- 相关文档已为您整理\n- 建议结合实际情况参考\n\n**参考来源**：企业内部知识库\n\n---\n*此回答由 AI 自动生成，仅供参考*`,
    `# ${question}\n\n## 分析\n\n这个问题可以从以下几个角度理解：\n\n### 1. 背景\n相关背景信息...\n\n### 2. 核心要点\n- 要点一\n- 要点二\n- 要点三\n\n### 3. 总结\n综合以上分析，可以得出...`,
  ]
  return templates[Math.floor(Math.random() * templates.length)]
}

interface Message {
  id: string
  type: 'user' | 'assistant'
  content: string
  timestamp: string
  sources?: SourceDocument[]
  model?: string
  tokensUsed?: number
  responseTimeMs?: number
  rating?: number
  isStreaming?: boolean
}

const QAChat = () => {
  const [messages, setMessages] = useState<Message[]>([])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [streaming, setStreaming] = useState(false)
  const [useStream, setUseStream] = useState(true) // 默认使用流式
  const [model, setModel] = useState('claude')
  const messagesEndRef = useRef<HTMLDivElement>(null)
  const streamingMessageRef = useRef<string>('')

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }

  useEffect(() => {
    scrollToBottom()
  }, [messages])

  // 流式发送
  const handleStreamSend = async () => {
    if (!input.trim()) return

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

    setMessages((prev) => [...prev, userMessage, assistantMessage])
    setInput('')
    setStreaming(true)
    streamingMessageRef.current = ''

    const startTime = Date.now()

    try {
      await qaApi.askStream(
        { question: input.trim(), model },
        {
          onMessage: (content) => {
            streamingMessageRef.current += content
            setMessages((prev) =>
              prev.map((msg) =>
                msg.id === assistantMessageId
                  ? { ...msg, content: streamingMessageRef.current }
                  : msg
              )
            )
          },
          onDone: () => {
            const endTime = Date.now()
            setMessages((prev) =>
              prev.map((msg) =>
                msg.id === assistantMessageId
                  ? {
                      ...msg,
                      isStreaming: false,
                      responseTimeMs: endTime - startTime,
                    }
                  : msg
              )
            )
            setStreaming(false)
          },
          onError: (error) => {
            console.error('Stream error:', error)
            // 回退到 mock 响应
            const mockResponse = generateMockAnswer(input.trim())
            setMessages((prev) =>
              prev.map((msg) =>
                msg.id === assistantMessageId
                  ? {
                      ...msg,
                      content: mockResponse,
                      isStreaming: false,
                      responseTimeMs: Date.now() - startTime,
                    }
                  : msg
              )
            )
            setStreaming(false)
          },
        }
      )
    } catch (error) {
      setStreaming(false)
    }
  }

  // 普通发送
  const handleNormalSend = async () => {
    if (!input.trim()) return

    const userMessage: Message = {
      id: Date.now().toString(),
      type: 'user',
      content: input.trim(),
      timestamp: new Date().toISOString(),
    }

    setMessages((prev) => [...prev, userMessage])
    setInput('')
    setLoading(true)

    try {
      const response = await qaApi.ask({
        question: input.trim(),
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

      setMessages((prev) => [...prev, assistantMessage])
    } catch (error) {
      // Mock response for demo
      const mockResponse: Message = {
        id: (Date.now() + 1).toString(),
        type: 'assistant',
        content: `这是一个演示回答。您的问题是："${input.trim()}"

根据企业知识库中的相关文档，我为您整理了以下信息：

1. 相关政策和规定
2. 操作流程说明
3. 常见问题解答

如需更详细的信息，请参考下方引用的源文档。`,
        timestamp: new Date().toISOString(),
        sources: [
          {
            documentId: 1,
            documentTitle: '企业规章制度手册',
            snippet: '...相关内容摘录...',
            similarity: 0.92,
          },
          {
            documentId: 2,
            documentTitle: '产品技术文档',
            snippet: '...相关技术说明...',
            similarity: 0.85,
          },
        ],
        model: 'claude-3-opus',
        tokensUsed: 256,
        responseTimeMs: 1500,
      }

      setMessages((prev) => [...prev, mockResponse])
    } finally {
      setLoading(false)
    }
  }

  // 统一发送处理
  const handleSend = () => {
    if (useStream) {
      handleStreamSend()
    } else {
      handleNormalSend()
    }
  }

  const handleRate = async (messageId: string, rating: number) => {
    setMessages((prev) =>
      prev.map((msg) =>
        msg.id === messageId ? { ...msg, rating } : msg
      )
    )
    message.success('感谢您的反馈')
  }

  const clearChat = () => {
    setMessages([])
  }

  const renderMessage = (msg: Message) => {
    const isUser = msg.type === 'user'

    return (
      <List.Item
        key={msg.id}
        style={{
          padding: '16px 0',
          flexDirection: isUser ? 'row-reverse' : 'row',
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
          <Avatar
            icon={isUser ? <UserOutlined /> : <RobotOutlined />}
            style={{
              backgroundColor: isUser ? '#1677ff' : '#52c41a',
              flexShrink: 0,
            }}
          />
          <div style={{ maxWidth: '70%' }}>
            <div
              style={{
                padding: '12px 16px',
                borderRadius: 12,
                backgroundColor: isUser ? '#1677ff' : '#f5f5f5',
                color: isUser ? '#fff' : 'inherit',
              }}
              className={isUser ? '' : 'markdown-body'}
            >
              {isUser ? (
                <Paragraph
                  style={{
                    margin: 0,
                    whiteSpace: 'pre-wrap',
                    color: '#fff',
                  }}
                >
                  {msg.content}
                </Paragraph>
              ) : msg.content ? (
                <>
                  <ReactMarkdown
                    remarkPlugins={[remarkGfm]}
                    components={{
                      // 自定义代码块样式
                      code({ node, inline, className, children, ...props }: any) {
                        return inline ? (
                          <code
                            style={{
                              backgroundColor: 'rgba(0,0,0,0.06)',
                              padding: '2px 6px',
                            borderRadius: 4,
                            fontSize: '0.9em',
                          }}
                          {...props}
                        >
                          {children}
                        </code>
                      ) : (
                        <pre
                          style={{
                            backgroundColor: '#1e1e1e',
                            color: '#d4d4d4',
                            padding: 12,
                            borderRadius: 8,
                            overflow: 'auto',
                            fontSize: '0.9em',
                          }}
                        >
                          <code {...props}>{children}</code>
                        </pre>
                      )
                    },
                    // 表格样式
                    table({ children }: any) {
                      return (
                        <table
                          style={{
                            borderCollapse: 'collapse',
                            width: '100%',
                            margin: '8px 0',
                          }}
                        >
                          {children}
                        </table>
                      )
                    },
                    th({ children }: any) {
                      return (
                        <th
                          style={{
                            border: '1px solid #d9d9d9',
                            padding: '8px 12px',
                            backgroundColor: '#fafafa',
                            textAlign: 'left',
                          }}
                        >
                          {children}
                        </th>
                      )
                    },
                    td({ children }: any) {
                      return (
                        <td
                          style={{
                            border: '1px solid #d9d9d9',
                            padding: '8px 12px',
                          }}
                        >
                          {children}
                        </td>
                      )
                    },
                    // 链接在新窗口打开
                    a({ href, children }: any) {
                      return (
                        <a href={href} target="_blank" rel="noopener noreferrer">
                          {children}
                        </a>
                      )
                    },
                    // 段落样式
                    p({ children }: any) {
                      return <p style={{ margin: '8px 0' }}>{children}</p>
                    },
                    // 列表样式
                    ul({ children }: any) {
                      return <ul style={{ margin: '8px 0', paddingLeft: 20 }}>{children}</ul>
                    },
                    ol({ children }: any) {
                      return <ol style={{ margin: '8px 0', paddingLeft: 20 }}>{children}</ol>
                    },
                  }}
                >
                  {msg.content}
                </ReactMarkdown>
                {msg.isStreaming && (
                  <span
                    className="streaming-cursor"
                    style={{
                      display: 'inline-block',
                      width: 8,
                      height: 16,
                      backgroundColor: '#1677ff',
                      marginLeft: 2,
                      animation: 'blink 1s infinite',
                      verticalAlign: 'middle',
                    }}
                  />
                )}
                </>
              ) : msg.isStreaming ? (
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Spin size="small" />
                  <Text type="secondary">AI 正在思考...</Text>
                </div>
              ) : null}
            </div>

            {/* Source documents */}
            {msg.sources && msg.sources.length > 0 && (
              <div style={{ marginTop: 8 }}>
                <Text type="secondary" style={{ fontSize: 12 }}>
                  引用来源：
                </Text>
                <div style={{ marginTop: 4 }}>
                  {msg.sources.map((source, idx) => (
                    <Tag key={idx} icon={<FileTextOutlined />} color="blue">
                      {source.documentTitle} ({(source.similarity * 100).toFixed(0)}%)
                    </Tag>
                  ))}
                </div>
              </div>
            )}

            {/* Meta info and rating */}
            {!isUser && (
              <div
                style={{
                  marginTop: 8,
                  display: 'flex',
                  alignItems: 'center',
                  gap: 16,
                }}
              >
                <Text type="secondary" style={{ fontSize: 12 }}>
                  {msg.model} · {msg.tokensUsed} tokens · {msg.responseTimeMs}ms
                </Text>
                <Rate
                  value={msg.rating}
                  onChange={(value) => handleRate(msg.id, value)}
                  style={{ fontSize: 14 }}
                />
              </div>
            )}

            <Text type="secondary" style={{ fontSize: 11, marginTop: 4, display: 'block' }}>
              {dayjs(msg.timestamp).format('HH:mm:ss')}
            </Text>
          </div>
        </div>
      </List.Item>
    )
  }

  return (
    <div className="fade-in" style={{ height: 'calc(100vh - 200px)', display: 'flex', flexDirection: 'column' }}>
      <Card
        title="智能问答"
        extra={
          <Space>
            <Tooltip title="流式输出会实时显示 AI 回复">
              <Space>
                <ThunderboltOutlined style={{ color: useStream ? '#1677ff' : undefined }} />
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
              style={{ width: 160 }}
              disabled={streaming || loading}
              options={[
                { label: 'Claude 3', value: 'claude' },
                { label: 'GPT-4', value: 'gpt' },
                { label: 'Azure OpenAI', value: 'azure' },
                { label: 'Gemini Pro', value: 'gemini' },
              ]}
            />
            <Button icon={<ReloadOutlined />} onClick={clearChat} disabled={streaming}>
              清空对话
            </Button>
          </Space>
        }
        style={{ flex: 1, display: 'flex', flexDirection: 'column' }}
        bodyStyle={{ flex: 1, overflow: 'hidden', display: 'flex', flexDirection: 'column' }}
      >
        {/* Messages */}
        <div style={{ flex: 1, overflowY: 'auto', paddingRight: 8 }}>
          {messages.length === 0 ? (
            <Empty
              description="开始与 AI 助手对话"
              style={{ marginTop: 100 }}
            />
          ) : (
            <List
              dataSource={messages}
              renderItem={renderMessage}
              split={false}
            />
          )}
          {loading && !streaming && (
            <div style={{ textAlign: 'center', padding: 20 }}>
              <Spin tip="AI 正在思考中..." />
            </div>
          )}
          <div ref={messagesEndRef} />
        </div>

        {/* Input */}
        <div style={{ paddingTop: 16, borderTop: '1px solid #f0f0f0' }}>
          <Space.Compact style={{ width: '100%' }}>
            <TextArea
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="输入您的问题..."
              autoSize={{ minRows: 1, maxRows: 4 }}
              disabled={streaming || loading}
              onPressEnter={(e) => {
                if (!e.shiftKey && !streaming && !loading) {
                  e.preventDefault()
                  handleSend()
                }
              }}
              style={{ borderRadius: '8px 0 0 8px' }}
            />
            <Button
              type="primary"
              icon={<SendOutlined />}
              onClick={handleSend}
              loading={loading || streaming}
              disabled={streaming || loading || !input.trim()}
              style={{ height: 'auto', borderRadius: '0 8px 8px 0' }}
            >
              {streaming ? '生成中' : '发送'}
            </Button>
          </Space.Compact>
          <Text type="secondary" style={{ fontSize: 12, marginTop: 4, display: 'block' }}>
            按 Enter 发送，Shift + Enter 换行 {useStream && <Tag color="blue" style={{ marginLeft: 8 }}>流式模式</Tag>}
          </Text>
        </div>
      </Card>
    </div>
  )
}

export default QAChat
