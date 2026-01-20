import { useState, useCallback, useEffect } from 'react'
import {
  Card,
  Input,
  Button,
  Space,
  Typography,
  Tabs,
  message,
  Tooltip,
  Tag,
  Divider,
  Switch,
} from 'antd'
import {
  EyeOutlined,
  EditOutlined,
  FileTextOutlined,
  BoldOutlined,
  ItalicOutlined,
  StrikethroughOutlined,
  OrderedListOutlined,
  UnorderedListOutlined,
  LinkOutlined,
  PictureOutlined,
  CodeOutlined,
  TableOutlined,
  FullscreenOutlined,
  FullscreenExitOutlined,
  DownloadOutlined,
  UploadOutlined,
  CopyOutlined,
  UndoOutlined,
  RedoOutlined,
} from '@ant-design/icons'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter'
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism'

const { TextArea } = Input
const { Text } = Typography
const { TabPane } = Tabs

// 默认 Markdown 内容
const defaultContent = `# 欢迎使用 MindFlow Markdown 编辑器

这是一个功能强大的 **Markdown 在线编辑器**，支持实时预览和多种格式。

## ✨ 功能特性

- 📝 实时预览
- 🎨 语法高亮
- 📊 表格支持
- ✅ 任务列表
- 🔗 链接和图片
- 💻 代码块

## 代码示例

\`\`\`javascript
// JavaScript 示例
const greeting = (name) => {
  return \`Hello, \${name}!\`;
};

console.log(greeting('MindFlow'));
\`\`\`

\`\`\`python
# Python 示例
def fibonacci(n):
    if n <= 1:
        return n
    return fibonacci(n-1) + fibonacci(n-2)

print([fibonacci(i) for i in range(10)])
\`\`\`

## 表格示例

| 功能 | 状态 | 说明 |
|------|------|------|
| 多轮对话 | ✅ | 支持上下文记忆 |
| 知识图谱 | ✅ | D3.js 可视化 |
| Markdown | ✅ | 实时编辑预览 |

## 任务列表

- [x] 完成基础功能
- [x] 添加语法高亮
- [ ] 支持图片上传
- [ ] 添加自动保存

## 数学公式（示例）

行内公式：$E = mc^2$

块级公式：

$$
\\sum_{i=1}^{n} x_i = x_1 + x_2 + ... + x_n
$$

---

> 💡 **提示**：使用工具栏可以快速插入各种 Markdown 元素

开始编辑你的文档吧！
`

// 工具栏按钮配置
const toolbarItems = [
  { key: 'bold', icon: <BoldOutlined />, title: '粗体', prefix: '**', suffix: '**', placeholder: '粗体文字' },
  { key: 'italic', icon: <ItalicOutlined />, title: '斜体', prefix: '*', suffix: '*', placeholder: '斜体文字' },
  { key: 'strikethrough', icon: <StrikethroughOutlined />, title: '删除线', prefix: '~~', suffix: '~~', placeholder: '删除线文字' },
  { key: 'divider1', type: 'divider' },
  { key: 'h1', icon: <span style={{ fontWeight: 'bold' }}>H1</span>, title: '一级标题', prefix: '# ', suffix: '', placeholder: '标题' },
  { key: 'h2', icon: <span style={{ fontWeight: 'bold' }}>H2</span>, title: '二级标题', prefix: '## ', suffix: '', placeholder: '标题' },
  { key: 'h3', icon: <span style={{ fontWeight: 'bold' }}>H3</span>, title: '三级标题', prefix: '### ', suffix: '', placeholder: '标题' },
  { key: 'divider2', type: 'divider' },
  { key: 'ul', icon: <UnorderedListOutlined />, title: '无序列表', prefix: '- ', suffix: '', placeholder: '列表项' },
  { key: 'ol', icon: <OrderedListOutlined />, title: '有序列表', prefix: '1. ', suffix: '', placeholder: '列表项' },
  { key: 'task', icon: <span>☑</span>, title: '任务列表', prefix: '- [ ] ', suffix: '', placeholder: '任务项' },
  { key: 'divider3', type: 'divider' },
  { key: 'link', icon: <LinkOutlined />, title: '链接', prefix: '[', suffix: '](url)', placeholder: '链接文字' },
  { key: 'image', icon: <PictureOutlined />, title: '图片', prefix: '![', suffix: '](url)', placeholder: '图片描述' },
  { key: 'code', icon: <CodeOutlined />, title: '行内代码', prefix: '`', suffix: '`', placeholder: 'code' },
  { key: 'codeblock', icon: <span>{'</>'}</span>, title: '代码块', prefix: '```js\n', suffix: '\n```', placeholder: '// 代码' },
  { key: 'table', icon: <TableOutlined />, title: '表格', prefix: '| 列1 | 列2 | 列3 |\n|-----|-----|-----|\n| ', suffix: ' |  |  |', placeholder: '内容' },
  { key: 'quote', icon: <span style={{ fontWeight: 'bold' }}>"</span>, title: '引用', prefix: '> ', suffix: '', placeholder: '引用文字' },
  { key: 'hr', icon: <span>—</span>, title: '分割线', prefix: '\n---\n', suffix: '', placeholder: '' },
]

const MarkdownEditor = () => {
  const [content, setContent] = useState(defaultContent)
  const [activeTab, setActiveTab] = useState('split')
  const [isFullscreen, setIsFullscreen] = useState(false)
  const [autoSave, setAutoSave] = useState(true)
  const [lastSaved, setLastSaved] = useState<Date | null>(null)
  const [wordCount, setWordCount] = useState({ chars: 0, words: 0, lines: 0 })
  const [history, setHistory] = useState<string[]>([defaultContent])
  const [historyIndex, setHistoryIndex] = useState(0)

  // 统计字数
  useEffect(() => {
    const chars = content.length
    const words = content.trim().split(/\s+/).filter(Boolean).length
    const lines = content.split('\n').length
    setWordCount({ chars, words, lines })
  }, [content])

  // 自动保存
  useEffect(() => {
    if (!autoSave) return
    
    const timer = setTimeout(() => {
      localStorage.setItem('mindflow-markdown-draft', content)
      setLastSaved(new Date())
    }, 2000)

    return () => clearTimeout(timer)
  }, [content, autoSave])

  // 加载草稿
  useEffect(() => {
    const draft = localStorage.getItem('mindflow-markdown-draft')
    if (draft) {
      setContent(draft)
      setHistory([draft])
    }
  }, [])

  // 记录历史
  const recordHistory = useCallback((newContent: string) => {
    setHistory((prev) => {
      const newHistory = prev.slice(0, historyIndex + 1)
      newHistory.push(newContent)
      return newHistory.slice(-50) // 最多保存50条历史
    })
    setHistoryIndex((prev) => Math.min(prev + 1, 49))
  }, [historyIndex])

  // 撤销
  const handleUndo = () => {
    if (historyIndex > 0) {
      setHistoryIndex(historyIndex - 1)
      setContent(history[historyIndex - 1])
    }
  }

  // 重做
  const handleRedo = () => {
    if (historyIndex < history.length - 1) {
      setHistoryIndex(historyIndex + 1)
      setContent(history[historyIndex + 1])
    }
  }

  // 内容变更
  const handleContentChange = (value: string) => {
    setContent(value)
    recordHistory(value)
  }

  // 插入文本
  const insertText = (prefix: string, suffix: string, placeholder: string) => {
    const textarea = document.querySelector('textarea') as HTMLTextAreaElement
    if (!textarea) return

    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const selectedText = content.substring(start, end) || placeholder

    const newContent = 
      content.substring(0, start) + 
      prefix + selectedText + suffix + 
      content.substring(end)

    setContent(newContent)
    recordHistory(newContent)

    // 设置光标位置
    setTimeout(() => {
      textarea.focus()
      const newCursorPos = start + prefix.length + selectedText.length
      textarea.setSelectionRange(newCursorPos, newCursorPos)
    }, 0)
  }

  // 导出 Markdown
  const handleExport = () => {
    const blob = new Blob([content], { type: 'text/markdown' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `document-${new Date().toISOString().slice(0, 10)}.md`
    a.click()
    URL.revokeObjectURL(url)
    message.success('导出成功')
  }

  // 导入 Markdown
  const handleImport = () => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = '.md,.markdown,.txt'
    input.onchange = (e) => {
      const file = (e.target as HTMLInputElement).files?.[0]
      if (file) {
        const reader = new FileReader()
        reader.onload = (event) => {
          const text = event.target?.result as string
          setContent(text)
          recordHistory(text)
          message.success('导入成功')
        }
        reader.readAsText(file)
      }
    }
    input.click()
  }

  // 复制内容
  const handleCopy = () => {
    navigator.clipboard.writeText(content)
    message.success('已复制到剪贴板')
  }

  // 渲染预览
  const renderPreview = () => (
    <div 
      className="markdown-preview"
      style={{ 
        padding: 16, 
        height: '100%', 
        overflowY: 'auto',
        backgroundColor: '#fff',
      }}
    >
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          code({ node, inline, className, children, ...props }: any) {
            const match = /language-(\w+)/.exec(className || '')
            return !inline && match ? (
              <SyntaxHighlighter
                style={oneDark}
                language={match[1]}
                PreTag="div"
                {...props}
              >
                {String(children).replace(/\n$/, '')}
              </SyntaxHighlighter>
            ) : (
              <code 
                style={{ 
                  backgroundColor: 'rgba(0,0,0,0.06)', 
                  padding: '2px 6px', 
                  borderRadius: 4 
                }} 
                {...props}
              >
                {children}
              </code>
            )
          },
          table({ children }: any) {
            return (
              <table style={{ borderCollapse: 'collapse', width: '100%', margin: '16px 0' }}>
                {children}
              </table>
            )
          },
          th({ children }: any) {
            return (
              <th style={{ 
                border: '1px solid #d9d9d9', 
                padding: '8px 12px', 
                backgroundColor: '#fafafa',
                textAlign: 'left',
              }}>
                {children}
              </th>
            )
          },
          td({ children }: any) {
            return (
              <td style={{ border: '1px solid #d9d9d9', padding: '8px 12px' }}>
                {children}
              </td>
            )
          },
          blockquote({ children }: any) {
            return (
              <blockquote style={{
                borderLeft: '4px solid #1677ff',
                margin: '16px 0',
                padding: '8px 16px',
                backgroundColor: '#f6f8fa',
              }}>
                {children}
              </blockquote>
            )
          },
          hr() {
            return <hr style={{ border: 'none', borderTop: '1px solid #d9d9d9', margin: '24px 0' }} />
          },
          a({ href, children }: any) {
            return (
              <a href={href} target="_blank" rel="noopener noreferrer" style={{ color: '#1677ff' }}>
                {children}
              </a>
            )
          },
          img({ src, alt }: any) {
            return (
              <img 
                src={src} 
                alt={alt} 
                style={{ maxWidth: '100%', borderRadius: 8, margin: '8px 0' }} 
              />
            )
          },
          // 任务列表支持
          li({ children, ...props }: any) {
            const text = String(children)
            if (text.startsWith('[ ] ') || text.startsWith('[x] ')) {
              const checked = text.startsWith('[x] ')
              return (
                <li style={{ listStyle: 'none', marginLeft: -20 }} {...props}>
                  <input type="checkbox" checked={checked} readOnly style={{ marginRight: 8 }} />
                  {text.slice(4)}
                </li>
              )
            }
            return <li {...props}>{children}</li>
          },
        }}
      >
        {content}
      </ReactMarkdown>
    </div>
  )

  // 工具栏
  const renderToolbar = () => (
    <div style={{ 
      display: 'flex', 
      flexWrap: 'wrap',
      gap: 4, 
      padding: '8px 12px', 
      borderBottom: '1px solid #f0f0f0',
      backgroundColor: '#fafafa',
    }}>
      <Tooltip title="撤销 (Ctrl+Z)">
        <Button 
          type="text" 
          size="small" 
          icon={<UndoOutlined />} 
          onClick={handleUndo}
          disabled={historyIndex <= 0}
        />
      </Tooltip>
      <Tooltip title="重做 (Ctrl+Y)">
        <Button 
          type="text" 
          size="small" 
          icon={<RedoOutlined />} 
          onClick={handleRedo}
          disabled={historyIndex >= history.length - 1}
        />
      </Tooltip>
      
      <Divider type="vertical" style={{ margin: '0 4px' }} />
      
      {toolbarItems.map((item) => {
        if (item.type === 'divider') {
          return <Divider key={item.key} type="vertical" style={{ margin: '0 4px' }} />
        }
        return (
          <Tooltip key={item.key} title={item.title}>
            <Button
              type="text"
              size="small"
              icon={item.icon}
              onClick={() => insertText(item.prefix!, item.suffix!, item.placeholder!)}
            />
          </Tooltip>
        )
      })}
      
      <Divider type="vertical" style={{ margin: '0 4px' }} />
      
      <Tooltip title="复制">
        <Button type="text" size="small" icon={<CopyOutlined />} onClick={handleCopy} />
      </Tooltip>
      <Tooltip title="导入">
        <Button type="text" size="small" icon={<UploadOutlined />} onClick={handleImport} />
      </Tooltip>
      <Tooltip title="导出">
        <Button type="text" size="small" icon={<DownloadOutlined />} onClick={handleExport} />
      </Tooltip>
      
      <div style={{ flex: 1 }} />
      
      <Space size={4}>
        <Text type="secondary" style={{ fontSize: 12 }}>
          {wordCount.chars} 字符 · {wordCount.words} 词 · {wordCount.lines} 行
        </Text>
        {lastSaved && (
          <Tag color="green" style={{ fontSize: 11 }}>
            已保存 {lastSaved.toLocaleTimeString()}
          </Tag>
        )}
      </Space>
    </div>
  )

  return (
    <div 
      className="fade-in" 
      style={{ 
        height: isFullscreen ? '100vh' : 'calc(100vh - 200px)',
        position: isFullscreen ? 'fixed' : 'relative',
        top: isFullscreen ? 0 : undefined,
        left: isFullscreen ? 0 : undefined,
        right: isFullscreen ? 0 : undefined,
        bottom: isFullscreen ? 0 : undefined,
        zIndex: isFullscreen ? 1000 : undefined,
        backgroundColor: '#fff',
      }}
    >
      <Card
        title={
          <Space>
            <FileTextOutlined />
            <span>Markdown 编辑器</span>
          </Space>
        }
        extra={
          <Space>
            <Space size={4}>
              <Text type="secondary" style={{ fontSize: 12 }}>自动保存</Text>
              <Switch size="small" checked={autoSave} onChange={setAutoSave} />
            </Space>
            <Tabs 
              activeKey={activeTab} 
              onChange={setActiveTab}
              size="small"
              style={{ marginBottom: 0 }}
            >
              <TabPane tab={<><EditOutlined /> 编辑</>} key="edit" />
              <TabPane tab={<><EyeOutlined /> 预览</>} key="preview" />
              <TabPane tab={<><span>◫</span> 分屏</>} key="split" />
            </Tabs>
            <Button
              type="text"
              icon={isFullscreen ? <FullscreenExitOutlined /> : <FullscreenOutlined />}
              onClick={() => setIsFullscreen(!isFullscreen)}
            />
          </Space>
        }
        style={{ height: '100%', display: 'flex', flexDirection: 'column' }}
        bodyStyle={{ flex: 1, padding: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}
      >
        {renderToolbar()}
        
        <div style={{ flex: 1, display: 'flex', overflow: 'hidden' }}>
          {/* 编辑区域 */}
          {(activeTab === 'edit' || activeTab === 'split') && (
            <div style={{ 
              flex: 1, 
              borderRight: activeTab === 'split' ? '1px solid #f0f0f0' : undefined,
              display: 'flex',
              flexDirection: 'column',
            }}>
              <TextArea
                value={content}
                onChange={(e) => handleContentChange(e.target.value)}
                placeholder="开始编写 Markdown..."
                style={{ 
                  flex: 1,
                  resize: 'none',
                  border: 'none',
                  borderRadius: 0,
                  fontFamily: 'Monaco, Menlo, "Ubuntu Mono", monospace',
                  fontSize: 14,
                  lineHeight: 1.6,
                  padding: 16,
                }}
              />
            </div>
          )}
          
          {/* 预览区域 */}
          {(activeTab === 'preview' || activeTab === 'split') && (
            <div style={{ flex: 1, overflow: 'hidden' }}>
              {renderPreview()}
            </div>
          )}
        </div>
      </Card>
    </div>
  )
}

export default MarkdownEditor
