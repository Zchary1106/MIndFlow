/**
 * 节点配置面板
 * 右侧面板，用于配置选中节点的属性
 */

import React, { useEffect } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  Form,
  Input,
  Select,
  InputNumber,
  Switch,
  Slider,
  Button,
  Space,
  Typography,
  Divider,
  Empty,
} from 'antd'
import {
  DeleteOutlined,
  CopyOutlined,
  SettingOutlined,
} from '@ant-design/icons'
import { useWorkflowStore, useSelectedNode } from '@/store/workflowStore'

const { Text, Title } = Typography
const { TextArea } = Input

const NodeConfigPanel: React.FC = () => {
  const [form] = Form.useForm()
  const selectedNode = useSelectedNode()
  const { updateNode, deleteNode } = useWorkflowStore()

  // 当选中节点变化时，更新表单
  useEffect(() => {
    if (selectedNode) {
      form.setFieldsValue(selectedNode.data)
    } else {
      form.resetFields()
    }
  }, [selectedNode, form])

  // 表单值变化时更新节点
  const handleValuesChange = (changedValues: any) => {
    if (selectedNode) {
      updateNode(selectedNode.id, changedValues)
    }
  }

  // 删除节点
  const handleDelete = () => {
    if (selectedNode) {
      deleteNode(selectedNode.id)
    }
  }

  // 复制节点
  const handleCopy = () => {
    // TODO: 实现复制功能
    console.log('Copy node:', selectedNode)
  }

  // 渲染不同类型节点的配置表单
  const renderNodeConfig = () => {
    if (!selectedNode) return null

    const nodeType = selectedNode.type

    switch (nodeType) {
      case 'input':
        return (
          <>
            <Form.Item label="输入类型" name="inputType">
              <Select>
                <Select.Option value="text">文本输入</Select.Option>
                <Select.Option value="file">文件上传</Select.Option>
                <Select.Option value="webhook">Webhook</Select.Option>
                <Select.Option value="schedule">定时触发</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="描述" name="description">
              <TextArea rows={2} placeholder="节点描述" />
            </Form.Item>
            <Form.Item label="默认值" name="defaultValue">
              <TextArea rows={3} placeholder="输入默认值" />
            </Form.Item>
          </>
        )

      case 'output':
        return (
          <>
            <Form.Item label="输出类型" name="outputType">
              <Select>
                <Select.Option value="text">文本输出</Select.Option>
                <Select.Option value="file">保存文件</Select.Option>
                <Select.Option value="notification">发送通知</Select.Option>
                <Select.Option value="api">API 响应</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="描述" name="description">
              <TextArea rows={2} placeholder="节点描述" />
            </Form.Item>
          </>
        )

      case 'agent':
        return (
          <>
            <Form.Item label="AI 模型" name="model">
              <Select>
                <Select.Option value="gpt-4">GPT-4</Select.Option>
                <Select.Option value="gpt-3.5-turbo">GPT-3.5 Turbo</Select.Option>
                <Select.Option value="claude-3">Claude 3</Select.Option>
                <Select.Option value="gemini-pro">Gemini Pro</Select.Option>
                <Select.Option value="custom">自定义</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="系统提示词" name="systemPrompt">
              <TextArea 
                rows={4} 
                placeholder="定义 AI 的角色和行为..." 
              />
            </Form.Item>
            <Form.Item label="温度" name="temperature">
              <Slider
                min={0}
                max={2}
                step={0.1}
                marks={{ 0: '精确', 1: '平衡', 2: '创意' }}
              />
            </Form.Item>
            <Form.Item label="最大 Token" name="maxTokens">
              <InputNumber 
                min={100} 
                max={128000} 
                step={100}
                style={{ width: '100%' }}
              />
            </Form.Item>
            <Form.Item label="流式输出" name="streaming" valuePropName="checked">
              <Switch />
            </Form.Item>
          </>
        )

      case 'tool':
        return (
          <>
            <Form.Item label="工具类型" name="toolType">
              <Select>
                <Select.Option value="knowledge-retrieval">知识库检索</Select.Option>
                <Select.Option value="http-request">HTTP 请求</Select.Option>
                <Select.Option value="code-executor">代码执行</Select.Option>
                <Select.Option value="data-transform">数据转换</Select.Option>
                <Select.Option value="database-query">数据库查询</Select.Option>
                <Select.Option value="email-sender">邮件发送</Select.Option>
              </Select>
            </Form.Item>
            {renderToolConfig()}
          </>
        )

      case 'condition':
        return (
          <>
            <Form.Item label="条件变量" name="variable">
              <Input placeholder="要判断的变量名" />
            </Form.Item>
            <Form.Item label="操作符" name="operator">
              <Select>
                <Select.Option value="equals">等于</Select.Option>
                <Select.Option value="not_equals">不等于</Select.Option>
                <Select.Option value="contains">包含</Select.Option>
                <Select.Option value="greater_than">大于</Select.Option>
                <Select.Option value="less_than">小于</Select.Option>
                <Select.Option value="is_empty">为空</Select.Option>
                <Select.Option value="not_empty">不为空</Select.Option>
                <Select.Option value="regex">正则匹配</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="比较值" name="compareValue">
              <Input placeholder="要比较的值" />
            </Form.Item>
          </>
        )

      default:
        return null
    }
  }

  // 渲染工具特定配置
  const renderToolConfig = () => {
    const toolType = (selectedNode?.data as any)?.toolType

    switch (toolType) {
      case 'knowledge-retrieval':
        return (
          <>
            <Form.Item label="知识库" name={['config', 'knowledgeBaseId']}>
              <Select placeholder="选择知识库">
                <Select.Option value="kb1">产品文档库</Select.Option>
                <Select.Option value="kb2">技术文档库</Select.Option>
                <Select.Option value="kb3">FAQ 知识库</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="检索数量" name={['config', 'topK']}>
              <InputNumber min={1} max={20} style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item label="相似度阈值" name={['config', 'threshold']}>
              <Slider min={0} max={1} step={0.05} />
            </Form.Item>
          </>
        )

      case 'http-request':
        return (
          <>
            <Form.Item label="请求方法" name={['config', 'method']}>
              <Select>
                <Select.Option value="GET">GET</Select.Option>
                <Select.Option value="POST">POST</Select.Option>
                <Select.Option value="PUT">PUT</Select.Option>
                <Select.Option value="DELETE">DELETE</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="URL" name={['config', 'url']}>
              <Input placeholder="https://api.example.com/..." />
            </Form.Item>
            <Form.Item label="请求头" name={['config', 'headers']}>
              <TextArea rows={3} placeholder='{"Authorization": "Bearer xxx"}' />
            </Form.Item>
            <Form.Item label="请求体" name={['config', 'body']}>
              <TextArea rows={4} placeholder="JSON 请求体..." />
            </Form.Item>
          </>
        )

      case 'code-executor':
        return (
          <>
            <Form.Item label="语言" name={['config', 'language']}>
              <Select>
                <Select.Option value="python">Python</Select.Option>
                <Select.Option value="javascript">JavaScript</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="代码" name={['config', 'code']}>
              <TextArea 
                rows={8} 
                placeholder="# 输入你的代码..."
                style={{ fontFamily: 'monospace' }}
              />
            </Form.Item>
          </>
        )

      default:
        return null
    }
  }

  // 获取节点类型显示名称
  const getNodeTypeName = (type?: string) => {
    const names: Record<string, string> = {
      input: '输入节点',
      output: '输出节点',
      agent: 'AI Agent',
      tool: '工具节点',
      condition: '条件判断',
    }
    return names[type || ''] || '未知节点'
  }

  return (
    <motion.div
      initial={{ x: 20, opacity: 0 }}
      animate={{ x: 0, opacity: 1 }}
      style={{
        width: 320,
        height: '100%',
        background: 'rgba(255, 255, 255, 0.95)',
        backdropFilter: 'blur(10px)',
        borderLeft: '1px solid #e2e8f0',
        display: 'flex',
        flexDirection: 'column',
        overflow: 'hidden',
      }}
    >
      {/* 头部 */}
      <div style={{
        padding: '16px',
        borderBottom: '1px solid #e2e8f0',
        background: 'linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%)',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <SettingOutlined style={{ fontSize: 16, color: '#667eea' }} />
          <Text strong style={{ fontSize: 15 }}>节点配置</Text>
        </div>
      </div>

      {/* 内容区 */}
      <div style={{ flex: 1, overflow: 'auto', padding: 16 }}>
        <AnimatePresence mode="wait">
          {selectedNode ? (
            <motion.div
              key={selectedNode.id}
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
            >
              {/* 节点信息 */}
              <div style={{
                padding: 12,
                background: 'linear-gradient(135deg, #667eea15 0%, #764ba215 100%)',
                borderRadius: 8,
                marginBottom: 16,
              }}>
                <Text type="secondary" style={{ fontSize: 12 }}>
                  {getNodeTypeName(selectedNode.type)}
                </Text>
                <Title level={5} style={{ margin: '4px 0 0 0' }}>
                  {selectedNode.data?.label || '未命名节点'}
                </Title>
              </div>

              {/* 基础配置 */}
              <Form
                form={form}
                layout="vertical"
                onValuesChange={handleValuesChange}
                size="small"
              >
                <Form.Item label="节点名称" name="label">
                  <Input placeholder="输入节点名称" />
                </Form.Item>

                <Divider style={{ margin: '16px 0' }}>类型配置</Divider>

                {renderNodeConfig()}
              </Form>

              {/* 操作按钮 */}
              <Divider style={{ margin: '16px 0' }} />
              <Space style={{ width: '100%' }}>
                <Button
                  icon={<CopyOutlined />}
                  onClick={handleCopy}
                  style={{ flex: 1 }}
                >
                  复制
                </Button>
                <Button
                  danger
                  icon={<DeleteOutlined />}
                  onClick={handleDelete}
                  style={{ flex: 1 }}
                >
                  删除
                </Button>
              </Space>
            </motion.div>
          ) : (
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              style={{
                height: '100%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={
                  <Text type="secondary">
                    选择一个节点查看配置
                  </Text>
                }
              />
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    </motion.div>
  )
}

export default NodeConfigPanel
