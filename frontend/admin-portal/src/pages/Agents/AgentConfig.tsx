import React, { useState, useEffect } from 'react';
import {
  Card,
  Table,
  Button,
  Space,
  Tag,
  Modal,
  Form,
  Input,
  Select,
  Slider,
  Switch,
  Checkbox,
  message,
  Popconfirm,
  Tooltip,
  Typography,
  Row,
  Col,
  Tabs,
  Statistic,
  Avatar,
  Descriptions,
  Drawer,
} from 'antd';
import {
  PlusOutlined,
  EditOutlined,
  DeleteOutlined,
  EyeOutlined,
  RobotOutlined,
  SettingOutlined,
  PlayCircleOutlined,
  PauseCircleOutlined,
  ShareAltOutlined,
  CopyOutlined,
  ExportOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import type { ColumnsType } from 'antd/es/table';
import type { TabsProps } from 'antd';
import {
  CustomAgentConfig,
  getCustomAgents,
  createCustomAgent,
  updateCustomAgent,
  deleteCustomAgent,
  publishCustomAgent,
} from '../../services/agentApi';

const { Title, Text, Paragraph } = Typography;
const { TextArea } = Input;
const { Option } = Select;

// 可用工具列表
const AVAILABLE_TOOLS = [
  { value: 'knowledge_search', label: '知识库搜索', description: '从知识库中搜索相关内容' },
  { value: 'document_summary', label: '文档摘要', description: '生成文档的摘要' },
  { value: 'data_analysis', label: '数据分析', description: '分析数据并生成统计报告' },
  { value: 'sql_query', label: 'SQL 查询', description: '执行 SQL 查询获取数据' },
  { value: 'web_scrape', label: '网页抓取', description: '从网页提取内容' },
];

// 模拟知识库列表
const KNOWLEDGE_BASES = [
  { id: 1, name: '公司文档库' },
  { id: 2, name: '产品手册' },
  { id: 3, name: '客户 FAQ' },
  { id: 4, name: '技术文档' },
];

const AgentConfig: React.FC = () => {
  const [agents, setAgents] = useState<CustomAgentConfig[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalVisible, setModalVisible] = useState(false);
  const [drawerVisible, setDrawerVisible] = useState(false);
  const [selectedAgent, setSelectedAgent] = useState<CustomAgentConfig | null>(null);
  const [editingAgent, setEditingAgent] = useState<CustomAgentConfig | null>(null);
  const [form] = Form.useForm();

  useEffect(() => {
    loadAgents();
  }, []);

  const loadAgents = async () => {
    setLoading(true);
    try {
      const res = await getCustomAgents();
      if (res.data) {
        setAgents(res.data);
      }
    } catch (error) {
      // 使用模拟数据
      setAgents([
        {
          id: 1,
          name: '客服助手',
          description: '专门处理客户咨询的智能助手',
          type: 'custom',
          systemPrompt: '你是一个专业的客服助手，负责回答客户的问题。请保持友好、专业的态度。',
          temperature: 0.7,
          maxTokens: 2000,
          tools: ['knowledge_search'],
          knowledgeBaseIds: [3],
          welcomeMessage: '您好！我是客服助手，有什么可以帮您？',
          isPublic: true,
          status: 'active',
          createdAt: '2024-12-01T10:00:00',
          updatedAt: '2024-12-05T15:30:00',
        },
        {
          id: 2,
          name: '技术文档助手',
          description: '帮助开发者查询技术文档和 API',
          type: 'custom',
          systemPrompt: '你是一个技术文档助手，专注于帮助开发者解答技术问题。',
          temperature: 0.5,
          maxTokens: 4000,
          tools: ['knowledge_search', 'document_summary'],
          knowledgeBaseIds: [4],
          welcomeMessage: '你好！需要什么技术帮助？',
          isPublic: false,
          status: 'active',
          createdAt: '2024-12-03T14:00:00',
          updatedAt: '2024-12-06T09:20:00',
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = () => {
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
    setModalVisible(true);
  };

  const handleEdit = (record: CustomAgentConfig) => {
    setEditingAgent(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleView = (record: CustomAgentConfig) => {
    setSelectedAgent(record);
    setDrawerVisible(true);
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteCustomAgent(id);
      message.success('删除成功');
      loadAgents();
    } catch (error) {
      message.error('删除失败');
    }
  };

  const handleToggleStatus = async (record: CustomAgentConfig) => {
    const newStatus = record.status === 'active' ? 'inactive' : 'active';
    try {
      if (record.id) {
        await updateCustomAgent(record.id, { ...record, status: newStatus });
        message.success(`已${newStatus === 'active' ? '启用' : '禁用'}`);
        loadAgents();
      }
    } catch (error) {
      message.error('操作失败');
    }
  };

  const handleTogglePublish = async (record: CustomAgentConfig) => {
    try {
      if (record.id) {
        await publishCustomAgent(record.id, !record.isPublic);
        message.success(record.isPublic ? '已取消发布' : '已发布');
        loadAgents();
      }
    } catch (error) {
      message.error('操作失败');
    }
  };

  const handleSave = async () => {
    try {
      const values = await form.validateFields();
      if (editingAgent?.id) {
        await updateCustomAgent(editingAgent.id, values);
        message.success('更新成功');
      } else {
        await createCustomAgent(values);
        message.success('创建成功');
      }
      setModalVisible(false);
      loadAgents();
    } catch (error) {
      console.error('Save failed', error);
    }
  };

  const handleCopy = (record: CustomAgentConfig) => {
    form.setFieldsValue({
      ...record,
      name: `${record.name} (副本)`,
      id: undefined,
    });
    setEditingAgent(null);
    setModalVisible(true);
  };

  const handleExport = () => {
    const data = JSON.stringify(agents, null, 2);
    const blob = new Blob([data], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'agents-config.json';
    a.click();
    URL.revokeObjectURL(url);
    message.success('导出成功');
  };

  const columns: ColumnsType<CustomAgentConfig> = [
    {
      title: 'Agent',
      key: 'name',
      render: (_, record) => (
        <Space>
          <Avatar
            style={{ backgroundColor: record.color || '#1890ff' }}
            icon={<RobotOutlined />}
          />
          <div>
            <div>
              <Text strong>{record.name}</Text>
              {record.isPublic && (
                <Tag color="green" className="ml-2">公开</Tag>
              )}
            </div>
            <Text type="secondary" className="text-xs">
              {record.description?.substring(0, 30)}...
            </Text>
          </div>
        </Space>
      ),
    },
    {
      title: '类型',
      dataIndex: 'type',
      key: 'type',
      width: 100,
      render: (type) => <Tag>{type || 'custom'}</Tag>,
    },
    {
      title: '工具',
      key: 'tools',
      width: 200,
      render: (_, record) => (
        <Space wrap>
          {record.tools?.slice(0, 2).map((tool) => (
            <Tag key={tool} color="blue">
              {AVAILABLE_TOOLS.find((t) => t.value === tool)?.label || tool}
            </Tag>
          ))}
          {(record.tools?.length || 0) > 2 && (
            <Tag>+{(record.tools?.length || 0) - 2}</Tag>
          )}
        </Space>
      ),
    },
    {
      title: '参数',
      key: 'params',
      width: 150,
      render: (_, record) => (
        <Space direction="vertical" size={0}>
          <Text type="secondary" className="text-xs">
            温度: {record.temperature}
          </Text>
          <Text type="secondary" className="text-xs">
            Token: {record.maxTokens}
          </Text>
        </Space>
      ),
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      width: 100,
      render: (status) => (
        <Tag color={status === 'active' ? 'success' : 'default'}>
          {status === 'active' ? '启用' : '禁用'}
        </Tag>
      ),
    },
    {
      title: '更新时间',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      width: 180,
      render: (time) => time ? new Date(time).toLocaleString() : '-',
    },
    {
      title: '操作',
      key: 'action',
      width: 280,
      render: (_, record) => (
        <Space size="small">
          <Tooltip title="查看">
            <Button
              type="text"
              size="small"
              icon={<EyeOutlined />}
              onClick={() => handleView(record)}
            />
          </Tooltip>
          <Tooltip title="编辑">
            <Button
              type="text"
              size="small"
              icon={<EditOutlined />}
              onClick={() => handleEdit(record)}
            />
          </Tooltip>
          <Tooltip title="复制">
            <Button
              type="text"
              size="small"
              icon={<CopyOutlined />}
              onClick={() => handleCopy(record)}
            />
          </Tooltip>
          <Tooltip title={record.status === 'active' ? '禁用' : '启用'}>
            <Button
              type="text"
              size="small"
              icon={record.status === 'active' ? <PauseCircleOutlined /> : <PlayCircleOutlined />}
              onClick={() => handleToggleStatus(record)}
            />
          </Tooltip>
          <Tooltip title={record.isPublic ? '取消发布' : '发布'}>
            <Button
              type="text"
              size="small"
              icon={<ShareAltOutlined />}
              style={{ color: record.isPublic ? '#52c41a' : undefined }}
              onClick={() => handleTogglePublish(record)}
            />
          </Tooltip>
          <Popconfirm
            title="确定删除此 Agent？"
            onConfirm={() => record.id && handleDelete(record.id)}
          >
            <Tooltip title="删除">
              <Button
                type="text"
                size="small"
                danger
                icon={<DeleteOutlined />}
              />
            </Tooltip>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  // 统计数据
  const stats = {
    total: agents.length,
    active: agents.filter((a) => a.status === 'active').length,
    public: agents.filter((a) => a.isPublic).length,
  };

  const tabItems: TabsProps['items'] = [
    {
      key: 'all',
      label: `全部 (${stats.total})`,
      children: (
        <Table
          columns={columns}
          dataSource={agents}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: 'active',
      label: `启用中 (${stats.active})`,
      children: (
        <Table
          columns={columns}
          dataSource={agents.filter((a) => a.status === 'active')}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
    {
      key: 'public',
      label: `已发布 (${stats.public})`,
      children: (
        <Table
          columns={columns}
          dataSource={agents.filter((a) => a.isPublic)}
          rowKey="id"
          loading={loading}
          pagination={{ pageSize: 10 }}
        />
      ),
    },
  ];

  return (
    <div className="p-6">
      {/* Header */}
      <div className="mb-6 flex justify-between items-center">
        <div>
          <Title level={4}>
            <SettingOutlined className="mr-2" />
            Agent 配置管理
          </Title>
          <Text type="secondary">
            创建和管理您的自定义 AI Agent，配置工具、知识库和参数
          </Text>
        </div>
        <Space>
          <Button icon={<ReloadOutlined />} onClick={loadAgents}>
            刷新
          </Button>
          <Button icon={<ExportOutlined />} onClick={handleExport}>
            导出
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={handleCreate}>
            创建 Agent
          </Button>
        </Space>
      </div>

      {/* Statistics */}
      <Row gutter={16} className="mb-6">
        <Col span={8}>
          <Card>
            <Statistic
              title="Agent 总数"
              value={stats.total}
              prefix={<RobotOutlined />}
            />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic
              title="启用中"
              value={stats.active}
              valueStyle={{ color: '#52c41a' }}
              prefix={<PlayCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={8}>
          <Card>
            <Statistic
              title="已发布"
              value={stats.public}
              valueStyle={{ color: '#1890ff' }}
              prefix={<ShareAltOutlined />}
            />
          </Card>
        </Col>
      </Row>

      {/* Table */}
      <Card>
        <Tabs items={tabItems} />
      </Card>

      {/* Create/Edit Modal */}
      <Modal
        title={editingAgent ? '编辑 Agent' : '创建 Agent'}
        open={modalVisible}
        onOk={handleSave}
        onCancel={() => setModalVisible(false)}
        width={800}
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
              <Form.Item name="type" label="类型">
                <Select>
                  <Option value="custom">自定义</Option>
                  <Option value="qa">问答</Option>
                  <Option value="analysis">分析</Option>
                  <Option value="summary">摘要</Option>
                </Select>
              </Form.Item>
            </Col>
          </Row>

          <Form.Item name="description" label="描述">
            <TextArea rows={2} placeholder="描述 Agent 的功能和用途" />
          </Form.Item>

          <Form.Item
            name="systemPrompt"
            label="系统提示词"
            rules={[{ required: true, message: '请输入系统提示词' }]}
          >
            <TextArea rows={4} placeholder="定义 Agent 的行为和角色..." />
          </Form.Item>

          <Form.Item name="welcomeMessage" label="欢迎语">
            <TextArea rows={2} placeholder="用户首次对话时的欢迎语" />
          </Form.Item>

          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="temperature" label="温度 (0-2)">
                <Slider
                  min={0}
                  max={2}
                  step={0.1}
                  marks={{ 0: '精确', 1: '平衡', 2: '创意' }}
                />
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
            <Checkbox.Group>
              <Row>
                {AVAILABLE_TOOLS.map((tool) => (
                  <Col span={12} key={tool.value}>
                    <Checkbox value={tool.value}>
                      {tool.label}
                      <Text type="secondary" className="ml-1 text-xs">
                        - {tool.description}
                      </Text>
                    </Checkbox>
                  </Col>
                ))}
              </Row>
            </Checkbox.Group>
          </Form.Item>

          <Form.Item name="knowledgeBaseIds" label="关联知识库">
            <Select mode="multiple" placeholder="选择要关联的知识库">
              {KNOWLEDGE_BASES.map((kb) => (
                <Option key={kb.id} value={kb.id}>
                  {kb.name}
                </Option>
              ))}
            </Select>
          </Form.Item>

          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="isPublic" valuePropName="checked" label="公开设置">
                <Switch checkedChildren="公开" unCheckedChildren="私有" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="status" label="状态">
                <Select>
                  <Option value="active">启用</Option>
                  <Option value="inactive">禁用</Option>
                </Select>
              </Form.Item>
            </Col>
          </Row>
        </Form>
      </Modal>

      {/* Detail Drawer */}
      <Drawer
        title="Agent 详情"
        placement="right"
        width={600}
        onClose={() => setDrawerVisible(false)}
        open={drawerVisible}
        extra={
          <Space>
            <Button onClick={() => selectedAgent && handleEdit(selectedAgent)}>
              编辑
            </Button>
          </Space>
        }
      >
        {selectedAgent && (
          <div>
            <div className="text-center mb-6">
              <Avatar
                size={64}
                style={{ backgroundColor: selectedAgent.color || '#1890ff' }}
                icon={<RobotOutlined />}
              />
              <Title level={4} className="mt-2 mb-0">
                {selectedAgent.name}
              </Title>
              <Space className="mt-2">
                <Tag color={selectedAgent.status === 'active' ? 'success' : 'default'}>
                  {selectedAgent.status === 'active' ? '启用' : '禁用'}
                </Tag>
                {selectedAgent.isPublic && <Tag color="green">公开</Tag>}
              </Space>
            </div>

            <Descriptions bordered column={1}>
              <Descriptions.Item label="描述">
                {selectedAgent.description || '-'}
              </Descriptions.Item>
              <Descriptions.Item label="类型">
                {selectedAgent.type || 'custom'}
              </Descriptions.Item>
              <Descriptions.Item label="系统提示词">
                <Paragraph
                  ellipsis={{ rows: 3, expandable: true }}
                  className="mb-0"
                >
                  {selectedAgent.systemPrompt}
                </Paragraph>
              </Descriptions.Item>
              <Descriptions.Item label="欢迎语">
                {selectedAgent.welcomeMessage || '-'}
              </Descriptions.Item>
              <Descriptions.Item label="温度">
                {selectedAgent.temperature}
              </Descriptions.Item>
              <Descriptions.Item label="最大 Token">
                {selectedAgent.maxTokens}
              </Descriptions.Item>
              <Descriptions.Item label="可用工具">
                <Space wrap>
                  {selectedAgent.tools?.map((tool) => (
                    <Tag key={tool} color="blue">
                      {AVAILABLE_TOOLS.find((t) => t.value === tool)?.label || tool}
                    </Tag>
                  ))}
                  {(!selectedAgent.tools || selectedAgent.tools.length === 0) && '-'}
                </Space>
              </Descriptions.Item>
              <Descriptions.Item label="关联知识库">
                <Space wrap>
                  {selectedAgent.knowledgeBaseIds?.map((id) => (
                    <Tag key={id}>
                      {KNOWLEDGE_BASES.find((kb) => kb.id === id)?.name || `ID: ${id}`}
                    </Tag>
                  ))}
                  {(!selectedAgent.knowledgeBaseIds || selectedAgent.knowledgeBaseIds.length === 0) && '-'}
                </Space>
              </Descriptions.Item>
              <Descriptions.Item label="创建时间">
                {selectedAgent.createdAt
                  ? new Date(selectedAgent.createdAt).toLocaleString()
                  : '-'}
              </Descriptions.Item>
              <Descriptions.Item label="更新时间">
                {selectedAgent.updatedAt
                  ? new Date(selectedAgent.updatedAt).toLocaleString()
                  : '-'}
              </Descriptions.Item>
            </Descriptions>
          </div>
        )}
      </Drawer>
    </div>
  );
};

export default AgentConfig;
