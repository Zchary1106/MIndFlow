import React, { useState, useEffect, useRef } from 'react';
import {
  Card,
  Row,
  Col,
  List,
  Avatar,
  Tag,
  Button,
  Input,
  Select,
  Space,
  Typography,
  Spin,
  Empty,
  Collapse,
  Timeline,
  Statistic,
  Badge,
  Tooltip,
  message,
  Tabs,
  Modal,
  Form,
  Slider,
  Switch,
  Checkbox,
  Popconfirm,
} from 'antd';
import {
  RobotOutlined,
  SendOutlined,
  SearchOutlined,
  FileTextOutlined,
  BarChartOutlined,
  MessageOutlined,
  ApartmentOutlined,
  CodeOutlined,
  BulbOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  ExclamationCircleOutlined,
  ToolOutlined,
  PlusOutlined,
  EditOutlined,
  DeleteOutlined,
  TranslationOutlined,
} from '@ant-design/icons';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import type { TabsProps } from 'antd';
import {
  AgentInfo,
  AgentResult,
  ChatMessage,
  CustomAgentConfig,
  getAgentList,
  agentChat,
  executeAgentTask,
  getCustomAgents,
  createCustomAgent,
  updateCustomAgent,
  deleteCustomAgent,
} from '../../services/agentApi';

const { Title, Text, Paragraph } = Typography;
const { TextArea } = Input;
const { Option } = Select;
const { Panel } = Collapse;

// Agent 图标映射
const agentIcons: Record<string, React.ReactNode> = {
  qa: <MessageOutlined />,
  search: <SearchOutlined />,
  summary: <FileTextOutlined />,
  analysis: <BarChartOutlined />,
  conversation: <MessageOutlined />,
  workflow: <ApartmentOutlined />,
  code: <CodeOutlined />,
  planner: <BulbOutlined />,
  translator: <TranslationOutlined />,
  custom: <RobotOutlined />,
};

// Agent 颜色映射
const agentColors: Record<string, string> = {
  qa: '#1890ff',
  search: '#52c41a',
  summary: '#faad14',
  analysis: '#eb2f96',
  conversation: '#722ed1',
  workflow: '#13c2c2',
  code: '#2f54eb',
  planner: '#fa541c',
  translator: '#9254de',
  custom: '#595959',
};

// 默认 Agent 列表（当后端未返回数据时使用）
const DEFAULT_AGENTS: AgentInfo[] = [
  {
    id: 'qa-agent',
    name: '智能问答 Agent',
    type: 'qa',
    typeName: '问答',
    description: '基于知识库进行智能问答，支持多轮对话和上下文理解',
    capabilities: ['知识库搜索', '多轮对话', 'RAG 增强'],
    status: 'idle',
  },
  {
    id: 'analysis-agent',
    name: '数据分析 Agent',
    type: 'analysis',
    typeName: '分析',
    description: '分析数据趋势，生成统计报告和可视化建议',
    capabilities: ['数据统计', '趋势分析', '异常检测'],
    status: 'idle',
  },
  {
    id: 'summary-agent',
    name: '文档摘要 Agent',
    type: 'summary',
    typeName: '摘要',
    description: '自动提取文档关键信息，生成结构化摘要',
    capabilities: ['关键信息提取', '摘要生成', '要点归纳'],
    status: 'idle',
  },
  {
    id: 'planner-agent',
    name: '任务规划 Agent',
    type: 'planner',
    typeName: '规划',
    description: '分解复杂任务，协调多个 Agent 协作完成目标',
    capabilities: ['任务分解', '多 Agent 协调', '执行规划'],
    status: 'idle',
  },
  {
    id: 'code-agent',
    name: '代码助手 Agent',
    type: 'code',
    typeName: '代码',
    description: '代码生成、解释、审查和转换，支持多种编程语言',
    capabilities: ['代码生成', '代码解释', '代码审查', '语言转换'],
    status: 'idle',
  },
  {
    id: 'translator-agent',
    name: '翻译 Agent',
    type: 'translator',
    typeName: '翻译',
    description: '多语言翻译，支持自动语言检测和多目标语言',
    capabilities: ['语言检测', '多语言翻译', '术语一致性'],
    status: 'idle',
  },
];

// 可用工具列表
const AVAILABLE_TOOLS = [
  { value: 'knowledge_search', label: '知识库搜索' },
  { value: 'document_summary', label: '文档摘要' },
  { value: 'data_analysis', label: '数据分析' },
  { value: 'sql_query', label: 'SQL 查询' },
  { value: 'web_scrape', label: '网页抓取' },
];

const Agents = () => {
  const [agents, setAgents] = useState<AgentInfo[]>(DEFAULT_AGENTS);
  const [customAgents, setCustomAgents] = useState<CustomAgentConfig[]>([]);
  const [loading, setLoading] = useState(false);
  const [selectedAgent, setSelectedAgent] = useState<string>('');
  const [inputValue, setInputValue] = useState('');
  const [chatHistory, setChatHistory] = useState<ChatMessage[]>([]);
  const [currentResult, setCurrentResult] = useState<AgentResult | null>(null);
  const [isExecuting, setIsExecuting] = useState(false);
  const [createModalVisible, setCreateModalVisible] = useState(false);
  const [editingAgent, setEditingAgent] = useState<CustomAgentConfig | null>(null);
  const [form] = Form.useForm();
  const chatContainerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    loadAgents();
    loadCustomAgents();
  }, []);

  useEffect(() => {
    // 滚动到底部
    if (chatContainerRef.current) {
      chatContainerRef.current.scrollTop = chatContainerRef.current.scrollHeight;
    }
  }, [chatHistory]);

  const loadAgents = async () => {
    setLoading(true);
    try {
      const res = await getAgentList();
      if (res.data && res.data.length > 0) {
        setAgents(res.data);
      } else {
        // 使用默认 Agent 列表
        setAgents(DEFAULT_AGENTS);
      }
    } catch (error) {
      console.error('Failed to load agents, using defaults', error);
      // 使用默认 Agent 列表
      setAgents(DEFAULT_AGENTS);
    } finally {
      setLoading(false);
    }
  };

  const loadCustomAgents = async () => {
    try {
      const res = await getCustomAgents();
      if (res.data) {
        setCustomAgents(res.data);
      }
    } catch (error) {
      console.error('Failed to load custom agents', error);
      // 使用 mock 数据
      setCustomAgents([
        {
          id: 1,
          name: '客服助手',
          description: '专门处理客户咨询的智能助手',
          type: 'custom',
          systemPrompt: '你是一个专业的客服助手，负责回答客户的问题...',
          temperature: 0.7,
          maxTokens: 2000,
          tools: ['knowledge_search'],
          knowledgeBaseIds: [1],
          isPublic: true,
          status: 'active',
        },
      ]);
    }
  };

  const handleCreateAgent = () => {
    setEditingAgent(null);
    form.resetFields();
    form.setFieldsValue({
      type: 'custom',
      temperature: 0.7,
      maxTokens: 2000,
      tools: [],
      knowledgeBaseIds: [],
      isPublic: false,
      status: 'active',
    });
    setCreateModalVisible(true);
  };

  const handleEditAgent = (agent: CustomAgentConfig) => {
    setEditingAgent(agent);
    form.setFieldsValue(agent);
    setCreateModalVisible(true);
  };

  const handleDeleteAgent = async (id: number) => {
    try {
      await deleteCustomAgent(id);
      message.success('删除成功');
      loadCustomAgents();
    } catch (error) {
      message.error('删除失败');
    }
  };

  const handleSaveAgent = async () => {
    try {
      const values = await form.validateFields();
      if (editingAgent?.id) {
        await updateCustomAgent(editingAgent.id, values);
        message.success('更新成功');
      } else {
        await createCustomAgent(values);
        message.success('创建成功');
      }
      setCreateModalVisible(false);
      loadCustomAgents();
    } catch (error) {
      console.error('Save agent failed', error);
    }
  };

  const handleSend = async () => {
    if (!inputValue.trim()) return;

    const userMessage: ChatMessage = {
      role: 'user',
      content: inputValue,
      timestamp: Date.now(),
    };

    setChatHistory([...chatHistory, userMessage]);
    setInputValue('');
    setIsExecuting(true);

    try {
      const res = await agentChat({
        message: inputValue,
        sessionId: 'session-' + Date.now(),
        history: chatHistory,
      });

      if (res.data) {
        setCurrentResult(res.data);
        const assistantMessage: ChatMessage = {
          role: 'assistant',
          content: res.data.output || '处理完成',
          timestamp: Date.now(),
        };
        setChatHistory((prev) => [...prev, assistantMessage]);
      }
    } catch (error) {
      message.error('执行失败');
    } finally {
      setIsExecuting(false);
    }
  };

  // 直接执行 Agent 任务（未来扩展用）
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  const handleExecuteTask = async (agentType: string, input: string) => {
    setIsExecuting(true);
    try {
      const res = await executeAgentTask({
        input,
        agentType,
      });

      if (res.data) {
        setCurrentResult(res.data);
        message.success('任务执行完成');
      }
    } catch (error) {
      message.error('执行失败');
    } finally {
      setIsExecuting(false);
    }
  };

  // Agent 列表面板
  const AgentListPanel = () => (
    <Card title="可用 Agent" className="h-full">
      <List
        loading={loading}
        dataSource={agents}
        renderItem={(agent) => (
          <List.Item
            className="cursor-pointer hover:bg-gray-50 rounded-lg p-3"
            onClick={() => setSelectedAgent(agent.type)}
          >
            <List.Item.Meta
              avatar={
                <Avatar
                  style={{ backgroundColor: agentColors[agent.type] || '#1890ff' }}
                  icon={agentIcons[agent.type] || <RobotOutlined />}
                />
              }
              title={
                <Space>
                  <Text strong>{agent.name}</Text>
                  <Badge
                    status={agent.status === 'idle' ? 'success' : 'processing'}
                    text={agent.status === 'idle' ? '空闲' : '运行中'}
                  />
                </Space>
              }
              description={agent.description}
            />
          </List.Item>
        )}
      />
    </Card>
  );

  // 对话面板
  const ChatPanel = () => (
    <Card
      title={
        <Space>
          <RobotOutlined />
          智能对话
          {selectedAgent && (
            <Tag color={agentColors[selectedAgent]}>
              {agents.find((a) => a.type === selectedAgent)?.name || selectedAgent}
            </Tag>
          )}
        </Space>
      }
      className="h-full flex flex-col"
      bodyStyle={{ flex: 1, display: 'flex', flexDirection: 'column', padding: 0 }}
    >
      {/* 聊天历史 */}
      <div
        ref={chatContainerRef}
        className="flex-1 overflow-y-auto p-4"
        style={{ maxHeight: 400, minHeight: 300 }}
      >
        {chatHistory.length === 0 ? (
          <Empty description="开始与 Agent 对话" />
        ) : (
          chatHistory.map((msg, index) => (
            <div
              key={index}
              className={`mb-4 flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}
            >
              <div
                className={`max-w-[80%] p-3 rounded-lg ${
                  msg.role === 'user' ? 'bg-blue-500 text-white' : 'bg-gray-100'
                }`}
              >
                {msg.role === 'user' ? (
                  <Text className="text-white">{msg.content}</Text>
                ) : (
                  <div className="markdown-content">
                    <ReactMarkdown
                      remarkPlugins={[remarkGfm]}
                      components={{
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
                        p({ children }: any) {
                          return <p style={{ margin: '4px 0' }}>{children}</p>
                        },
                        ul({ children }: any) {
                          return <ul style={{ margin: '4px 0', paddingLeft: 20 }}>{children}</ul>
                        },
                        ol({ children }: any) {
                          return <ol style={{ margin: '4px 0', paddingLeft: 20 }}>{children}</ol>
                        },
                      }}
                    >
                      {msg.content}
                    </ReactMarkdown>
                  </div>
                )}
                <div className="text-xs mt-1 opacity-70">
                  {new Date(msg.timestamp).toLocaleTimeString()}
                </div>
              </div>
            </div>
          ))
        )}
        {isExecuting && (
          <div className="flex justify-start mb-4">
            <div className="bg-gray-100 p-3 rounded-lg">
              <Spin size="small" /> <Text type="secondary">思考中...</Text>
            </div>
          </div>
        )}
      </div>

      {/* 输入区域 */}
      <div className="border-t p-4">
        <Space.Compact style={{ width: '100%' }}>
          <Select
            value={selectedAgent || undefined}
            placeholder="自动选择 Agent"
            style={{ width: 160 }}
            allowClear
            onChange={setSelectedAgent}
          >
            {agents.map((agent) => (
              <Option key={agent.type} value={agent.type}>
                {agent.name}
              </Option>
            ))}
          </Select>
          <TextArea
            value={inputValue}
            onChange={(e) => setInputValue(e.target.value)}
            placeholder="输入您的问题或任务..."
            autoSize={{ minRows: 1, maxRows: 3 }}
            onPressEnter={(e) => {
              if (!e.shiftKey) {
                e.preventDefault();
                handleSend();
              }
            }}
            style={{ flex: 1 }}
          />
          <Button
            type="primary"
            icon={<SendOutlined />}
            onClick={handleSend}
            loading={isExecuting}
          >
            发送
          </Button>
        </Space.Compact>
      </div>
    </Card>
  );

  // 执行结果面板
  const ResultPanel = () => (
    <Card title="执行详情" className="h-full">
      {currentResult ? (
        <div>
          {/* 基本信息 */}
          <Row gutter={16} className="mb-4">
            <Col span={6}>
              <Statistic
                title="状态"
                value={currentResult.success ? '成功' : '失败'}
                valueStyle={{ color: currentResult.success ? '#52c41a' : '#ff4d4f' }}
                prefix={
                  currentResult.success ? <CheckCircleOutlined /> : <ExclamationCircleOutlined />
                }
              />
            </Col>
            <Col span={6}>
              <Statistic
                title="耗时"
                value={currentResult.executionTime}
                suffix="ms"
                prefix={<ClockCircleOutlined />}
              />
            </Col>
            <Col span={6}>
              <Statistic title="迭代次数" value={currentResult.iterations} />
            </Col>
            <Col span={6}>
              <Statistic
                title="Token 用量"
                value={currentResult.tokenUsage?.totalTokens || 0}
              />
            </Col>
          </Row>

          {/* 思考过程 */}
          {currentResult.thoughtProcess && currentResult.thoughtProcess.length > 0 && (
            <Collapse defaultActiveKey={['thought']} className="mb-4">
              <Panel
                header={
                  <Space>
                    <BulbOutlined />
                    思考过程 ({currentResult.thoughtProcess.length} 步)
                  </Space>
                }
                key="thought"
              >
                <Timeline>
                  {currentResult.thoughtProcess.map((step, index) => (
                    <Timeline.Item
                      key={index}
                      color={step.observation ? 'green' : 'blue'}
                      dot={step.action === 'generate_answer' ? <CheckCircleOutlined /> : undefined}
                    >
                      <div className="mb-2">
                        <Tag color="blue">Step {step.step}</Tag>
                        <Text strong>{step.thought}</Text>
                      </div>
                      {step.action && (
                        <div className="text-gray-500 text-sm">
                          <Tag color="orange">Action: {step.action}</Tag>
                          {step.actionInput && (
                            <Text type="secondary" className="ml-2">
                              {step.actionInput.substring(0, 100)}...
                            </Text>
                          )}
                        </div>
                      )}
                      {step.observation && (
                        <div className="mt-1 p-2 bg-gray-50 rounded text-sm">
                          <Text type="secondary">观察: {step.observation}</Text>
                        </div>
                      )}
                    </Timeline.Item>
                  ))}
                </Timeline>
              </Panel>
            </Collapse>
          )}

          {/* 工具使用 */}
          {currentResult.toolUsages && currentResult.toolUsages.length > 0 && (
            <Collapse className="mb-4">
              <Panel
                header={
                  <Space>
                    <ToolOutlined />
                    工具调用 ({currentResult.toolUsages.length} 次)
                  </Space>
                }
                key="tools"
              >
                <List
                  size="small"
                  dataSource={currentResult.toolUsages}
                  renderItem={(tool) => (
                    <List.Item>
                      <List.Item.Meta
                        avatar={
                          <Badge
                            status={tool.success ? 'success' : 'error'}
                            text={tool.toolName}
                          />
                        }
                        description={
                          <div>
                            <div>
                              <Text type="secondary">耗时: {tool.duration}ms</Text>
                            </div>
                            <div className="text-xs text-gray-400 mt-1">
                              输出: {tool.output?.substring(0, 100)}...
                            </div>
                          </div>
                        }
                      />
                    </List.Item>
                  )}
                />
              </Panel>
            </Collapse>
          )}

          {/* 错误信息 */}
          {currentResult.error && (
            <div className="p-3 bg-red-50 rounded border border-red-200">
              <Text type="danger">{currentResult.error}</Text>
            </div>
          )}
        </div>
      ) : (
        <Empty description="暂无执行结果" />
      )}
    </Card>
  );

  // Agent 能力卡片
  const AgentCapabilitiesPanel = () => (
    <Card title="Agent 能力概览">
      <Row gutter={[16, 16]}>
        {agents.map((agent) => (
          <Col key={agent.type} xs={24} sm={12} md={8} lg={6}>
            <Card
              size="small"
              hoverable
              onClick={() => setSelectedAgent(agent.type)}
              style={{
                borderColor: selectedAgent === agent.type ? agentColors[agent.type] : undefined,
              }}
            >
              <div className="text-center mb-2">
                <Avatar
                  size={48}
                  style={{ backgroundColor: agentColors[agent.type] || '#1890ff' }}
                  icon={agentIcons[agent.type] || <RobotOutlined />}
                />
              </div>
              <div className="text-center">
                <Text strong>{agent.name}</Text>
              </div>
              <div className="mt-2">
                {agent.capabilities?.slice(0, 3).map((cap, i) => (
                  <Tag key={i} className="mb-1">
                    {cap}
                  </Tag>
                ))}
              </div>
            </Card>
          </Col>
        ))}
      </Row>
    </Card>
  );

  // 自定义 Agent 面板
  const CustomAgentsPanel = () => (
    <div>
      <div className="mb-4 flex justify-between items-center">
        <Text type="secondary">创建和管理您的自定义 Agent</Text>
        <Button type="primary" icon={<PlusOutlined />} onClick={handleCreateAgent}>
          创建 Agent
        </Button>
      </div>
      <Row gutter={[16, 16]}>
        {customAgents.map((agent) => (
          <Col key={agent.id} xs={24} sm={12} md={8} lg={6}>
            <Card
              hoverable
              actions={[
                <Tooltip title="编辑" key="edit">
                  <EditOutlined onClick={() => handleEditAgent(agent)} />
                </Tooltip>,
                <Popconfirm
                  title="确定删除此 Agent？"
                  onConfirm={() => agent.id && handleDeleteAgent(agent.id)}
                  key="delete"
                >
                  <DeleteOutlined style={{ color: '#ff4d4f' }} />
                </Popconfirm>,
              ]}
            >
              <Card.Meta
                avatar={
                  <Avatar
                    size={48}
                    style={{ backgroundColor: agent.color || '#595959' }}
                    icon={<RobotOutlined />}
                  />
                }
                title={
                  <Space>
                    {agent.name}
                    {agent.isPublic && <Tag color="green">公开</Tag>}
                  </Space>
                }
                description={
                  <div>
                    <Paragraph ellipsis={{ rows: 2 }} className="mb-2">
                      {agent.description}
                    </Paragraph>
                    <div>
                      <Tag color="blue">{agent.type}</Tag>
                      <Tag>温度: {agent.temperature}</Tag>
                    </div>
                    <div className="mt-2">
                      {agent.tools.slice(0, 2).map((tool) => (
                        <Tag key={tool} className="mb-1">
                          {AVAILABLE_TOOLS.find((t) => t.value === tool)?.label || tool}
                        </Tag>
                      ))}
                      {agent.tools.length > 2 && (
                        <Tag>+{agent.tools.length - 2}</Tag>
                      )}
                    </div>
                  </div>
                }
              />
            </Card>
          </Col>
        ))}
        {customAgents.length === 0 && (
          <Col span={24}>
            <Empty
              description="暂无自定义 Agent"
              image={Empty.PRESENTED_IMAGE_SIMPLE}
            >
              <Button type="primary" onClick={handleCreateAgent}>
                创建第一个 Agent
              </Button>
            </Empty>
          </Col>
        )}
      </Row>
    </div>
  );

  // 创建/编辑 Agent Modal
  const CreateAgentModal = () => (
    <Modal
      title={editingAgent ? '编辑 Agent' : '创建 Agent'}
      open={createModalVisible}
      onOk={handleSaveAgent}
      onCancel={() => setCreateModalVisible(false)}
      width={700}
      okText={editingAgent ? '更新' : '创建'}
      cancelText="取消"
    >
      <Form form={form} layout="vertical">
        <Row gutter={16}>
          <Col span={12}>
            <Form.Item
              name="name"
              label="Agent 名称"
              rules={[{ required: true, message: '请输入名称' }]}
            >
              <Input placeholder="例如：客服助手" />
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item
              name="type"
              label="类型"
              initialValue="custom"
            >
              <Select placeholder="选择类型">
                <Option value="custom">自定义</Option>
                <Option value="qa">问答</Option>
                <Option value="analysis">分析</Option>
                <Option value="summary">摘要</Option>
              </Select>
            </Form.Item>
          </Col>
        </Row>

        <Form.Item
          name="model"
          label="AI 模型"
          initialValue="claude"
        >
          <Select placeholder="选择 AI 模型">
            <Option value="claude">Claude 3</Option>
            <Option value="gpt">GPT-4</Option>
            <Option value="azure">Azure OpenAI</Option>
            <Option value="gemini">Gemini Pro</Option>
          </Select>
        </Form.Item>

        <Form.Item
          name="description"
          label="描述"
          rules={[{ required: true, message: '请输入描述' }]}
        >
          <Input.TextArea rows={2} placeholder="描述 Agent 的功能和用途" />
        </Form.Item>

        <Form.Item
          name="systemPrompt"
          label="系统提示词"
          rules={[{ required: true, message: '请输入系统提示词' }]}
          tooltip="定义 Agent 的行为和角色"
        >
          <Input.TextArea
            rows={4}
            placeholder="你是一个专业的助手，负责..."
          />
        </Form.Item>

        <Form.Item
          name="welcomeMessage"
          label="欢迎语"
        >
          <Input.TextArea
            rows={2}
            placeholder="你好！我是您的专属助手，有什么可以帮您？"
          />
        </Form.Item>

        <Row gutter={16}>
          <Col span={12}>
            <Form.Item name="temperature" label="温度 (Temperature)">
              <Slider min={0} max={2} step={0.1} marks={{ 0: '精确', 1: '平衡', 2: '创意' }} />
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item name="maxTokens" label="最大 Token 数">
              <Select>
                <Option value={1000}>1000</Option>
                <Option value={2000}>2000</Option>
                <Option value={4000}>4000</Option>
                <Option value={8000}>8000</Option>
                <Option value={16000}>16000</Option>
              </Select>
            </Form.Item>
          </Col>
        </Row>

        <Form.Item name="tools" label="可用工具">
          <Checkbox.Group options={AVAILABLE_TOOLS} />
        </Form.Item>

        <Form.Item name="knowledgeBaseIds" label="关联知识库">
          <Select mode="multiple" placeholder="选择要关联的知识库">
            <Option value={1}>公司文档库</Option>
            <Option value={2}>产品手册</Option>
            <Option value={3}>客户 FAQ</Option>
            <Option value={4}>技术文档</Option>
          </Select>
        </Form.Item>

        <Form.Item name="isPublic" valuePropName="checked">
          <Switch checkedChildren="公开" unCheckedChildren="私有" />
          <Text type="secondary" className="ml-2">
            公开的 Agent 可被其他用户使用
          </Text>
        </Form.Item>
      </Form>
    </Modal>
  );

  const tabItems: TabsProps['items'] = [
    {
      key: 'chat',
      label: (
        <span>
          <MessageOutlined /> 智能对话
        </span>
      ),
      children: (
        <Row gutter={16}>
          <Col xs={24} lg={6}>
            <AgentListPanel />
          </Col>
          <Col xs={24} lg={10}>
            <ChatPanel />
          </Col>
          <Col xs={24} lg={8}>
            <ResultPanel />
          </Col>
        </Row>
      ),
    },
    {
      key: 'overview',
      label: (
        <span>
          <RobotOutlined /> Agent 概览
        </span>
      ),
      children: <AgentCapabilitiesPanel />,
    },
    {
      key: 'custom',
      label: (
        <span>
          <PlusOutlined /> 自定义 Agent
        </span>
      ),
      children: <CustomAgentsPanel />,
    },
  ];

  return (
    <div className="p-6">
      <div className="mb-6">
        <Title level={4}>
          <RobotOutlined className="mr-2" />
          AI Agent 工作台
        </Title>
        <Text type="secondary">
          智能代理系统，支持问答、分析、摘要、规划等多种能力
        </Text>
      </div>

      <Tabs defaultActiveKey="chat" items={tabItems} />
      <CreateAgentModal />
    </div>
  );
};

export default Agents;
