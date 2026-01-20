import React, { useState } from 'react';
import {
  Card,
  Tabs,
  Form,
  Input,
  Switch,
  Select,
  Button,
  Slider,
  InputNumber,
  message,
  Divider,
  Space,
  Tag,
  Typography,
  Alert,
  Row,
  Col,
  TimePicker,
  Upload,
  ColorPicker,
} from 'antd';
import {
  SettingOutlined,
  BellOutlined,
  RobotOutlined,
  SkinOutlined,
  DatabaseOutlined,
  SafetyOutlined,
  InfoCircleOutlined,
  SaveOutlined,
  ReloadOutlined,
  UploadOutlined,
  CloudServerOutlined,
} from '@ant-design/icons';
import type { TabsProps } from 'antd';
import dayjs from 'dayjs';

const { Title, Text, Paragraph } = Typography;
const { Option } = Select;
const { TextArea } = Input;

const Settings: React.FC = () => {
  const [generalForm] = Form.useForm();
  const [notificationForm] = Form.useForm();
  const [aiForm] = Form.useForm();
  const [loading, setLoading] = useState(false);

  // 通用设置
  const GeneralSettings = () => (
    <Form
      form={generalForm}
      layout="vertical"
      initialValues={{
        siteName: '企业知识问答平台',
        siteDescription: '基于AI的智能知识管理与问答系统',
        language: 'zh-CN',
        timezone: 'Asia/Shanghai',
        pageSize: 20,
        sessionTimeout: 30,
        enableRegistration: true,
        enableGuestAccess: false,
      }}
    >
      <Title level={5}>基本信息</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="站点名称" name="siteName">
            <Input placeholder="请输入站点名称" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="默认语言" name="language">
            <Select>
              <Option value="zh-CN">简体中文</Option>
              <Option value="en-US">English</Option>
              <Option value="ja-JP">日本語</Option>
            </Select>
          </Form.Item>
        </Col>
      </Row>
      <Form.Item label="站点描述" name="siteDescription">
        <TextArea rows={3} placeholder="请输入站点描述" />
      </Form.Item>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="时区设置" name="timezone">
            <Select>
              <Option value="Asia/Shanghai">Asia/Shanghai (UTC+8)</Option>
              <Option value="Asia/Tokyo">Asia/Tokyo (UTC+9)</Option>
              <Option value="America/New_York">America/New_York (UTC-5)</Option>
              <Option value="Europe/London">Europe/London (UTC+0)</Option>
            </Select>
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="默认分页大小" name="pageSize">
            <Select>
              <Option value={10}>10 条/页</Option>
              <Option value={20}>20 条/页</Option>
              <Option value={50}>50 条/页</Option>
              <Option value={100}>100 条/页</Option>
            </Select>
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>访问控制</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="会话超时时间(分钟)" name="sessionTimeout">
            <InputNumber min={5} max={120} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="开放注册" name="enableRegistration" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
        </Col>
      </Row>
      <Form.Item label="允许访客访问" name="enableGuestAccess" valuePropName="checked">
        <Switch checkedChildren="开启" unCheckedChildren="关闭" />
      </Form.Item>
    </Form>
  );

  // 通知设置
  const NotificationSettings = () => (
    <Form
      form={notificationForm}
      layout="vertical"
      initialValues={{
        enableEmailNotification: true,
        enableSystemNotification: true,
        enableBrowserNotification: false,
        emailDigest: 'daily',
        notifyOnNewDocument: true,
        notifyOnTaskComplete: true,
        notifyOnQAReply: true,
        quietHoursStart: dayjs('22:00', 'HH:mm'),
        quietHoursEnd: dayjs('08:00', 'HH:mm'),
      }}
    >
      <Title level={5}>通知渠道</Title>
      <Row gutter={24}>
        <Col span={8}>
          <Form.Item label="邮件通知" name="enableEmailNotification" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
        </Col>
        <Col span={8}>
          <Form.Item label="系统通知" name="enableSystemNotification" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
        </Col>
        <Col span={8}>
          <Form.Item label="浏览器通知" name="enableBrowserNotification" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
        </Col>
      </Row>
      <Form.Item label="邮件摘要频率" name="emailDigest">
        <Select style={{ width: 200 }}>
          <Option value="realtime">实时</Option>
          <Option value="hourly">每小时</Option>
          <Option value="daily">每日</Option>
          <Option value="weekly">每周</Option>
          <Option value="never">从不</Option>
        </Select>
      </Form.Item>

      <Divider />
      <Title level={5}>通知事件</Title>
      <Row gutter={24}>
        <Col span={8}>
          <Form.Item label="新文档上传" name="notifyOnNewDocument" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Col>
        <Col span={8}>
          <Form.Item label="任务完成" name="notifyOnTaskComplete" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Col>
        <Col span={8}>
          <Form.Item label="问答回复" name="notifyOnQAReply" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>免打扰设置</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="免打扰开始时间" name="quietHoursStart">
            <TimePicker format="HH:mm" style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="免打扰结束时间" name="quietHoursEnd">
            <TimePicker format="HH:mm" style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>
    </Form>
  );

  // AI 设置
  const AISettings = () => (
    <Form
      form={aiForm}
      layout="vertical"
      initialValues={{
        defaultModel: 'gpt-4',
        embeddingModel: 'text-embedding-ada-002',
        temperature: 0.7,
        maxTokens: 2048,
        topK: 5,
        similarityThreshold: 0.75,
        enableCache: true,
        cacheExpiration: 24,
      }}
    >
      <Alert
        message="AI 服务配置"
        description="调整以下参数会影响问答质量和响应速度，建议在专业人员指导下修改。"
        type="info"
        showIcon
        style={{ marginBottom: 24 }}
      />

      <Title level={5}>模型配置</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="默认对话模型" name="defaultModel">
            <Select>
              <Option value="gpt-4">GPT-4 (推荐)</Option>
              <Option value="gpt-4-turbo">GPT-4 Turbo</Option>
              <Option value="gpt-3.5-turbo">GPT-3.5 Turbo</Option>
              <Option value="claude-3-opus">Claude 3 Opus</Option>
              <Option value="claude-3-sonnet">Claude 3 Sonnet</Option>
            </Select>
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="向量化模型" name="embeddingModel">
            <Select>
              <Option value="text-embedding-ada-002">text-embedding-ada-002</Option>
              <Option value="text-embedding-3-small">text-embedding-3-small</Option>
              <Option value="text-embedding-3-large">text-embedding-3-large</Option>
            </Select>
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>生成参数</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="Temperature (创意度)" name="temperature">
            <Slider min={0} max={2} step={0.1} marks={{ 0: '精确', 1: '平衡', 2: '创意' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="最大Token数" name="maxTokens">
            <InputNumber min={256} max={8192} step={256} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>检索参数</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="Top-K (检索数量)" name="topK">
            <Slider min={1} max={20} marks={{ 1: '1', 5: '5', 10: '10', 20: '20' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="相似度阈值" name="similarityThreshold">
            <Slider min={0} max={1} step={0.05} marks={{ 0: '0', 0.5: '0.5', 1: '1' }} />
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>缓存设置</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="启用结果缓存" name="enableCache" valuePropName="checked">
            <Switch checkedChildren="开启" unCheckedChildren="关闭" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="缓存过期时间(小时)" name="cacheExpiration">
            <InputNumber min={1} max={168} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>
    </Form>
  );

  // 主题设置
  const ThemeSettings = () => {
    const [primaryColor, setPrimaryColor] = useState('#1890ff');
    
    return (
      <div>
        <Title level={5}>外观设置</Title>
        <Row gutter={24}>
          <Col span={12}>
            <Form.Item label="主题模式">
              <Select defaultValue="light" style={{ width: '100%' }}>
                <Option value="light">浅色模式</Option>
                <Option value="dark">深色模式</Option>
                <Option value="auto">跟随系统</Option>
              </Select>
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item label="主题色">
              <ColorPicker value={primaryColor} onChange={(c) => setPrimaryColor(c.toHexString())} />
            </Form.Item>
          </Col>
        </Row>

        <Divider />
        <Title level={5}>布局设置</Title>
        <Row gutter={24}>
          <Col span={12}>
            <Form.Item label="侧边栏布局">
              <Select defaultValue="side" style={{ width: '100%' }}>
                <Option value="side">侧边菜单</Option>
                <Option value="top">顶部菜单</Option>
                <Option value="mix">混合菜单</Option>
              </Select>
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item label="内容宽度">
              <Select defaultValue="fluid" style={{ width: '100%' }}>
                <Option value="fluid">流式</Option>
                <Option value="fixed">固定宽度</Option>
              </Select>
            </Form.Item>
          </Col>
        </Row>
        <Row gutter={24}>
          <Col span={8}>
            <Form.Item label="固定头部">
              <Switch defaultChecked />
            </Form.Item>
          </Col>
          <Col span={8}>
            <Form.Item label="固定侧边栏">
              <Switch defaultChecked />
            </Form.Item>
          </Col>
          <Col span={8}>
            <Form.Item label="显示标签栏">
              <Switch defaultChecked />
            </Form.Item>
          </Col>
        </Row>

        <Divider />
        <Title level={5}>预设主题</Title>
        <Space wrap>
          {['#1890ff', '#52c41a', '#faad14', '#eb2f96', '#722ed1', '#13c2c2'].map((color) => (
            <div
              key={color}
              onClick={() => setPrimaryColor(color)}
              style={{
                width: 40,
                height: 40,
                borderRadius: 8,
                backgroundColor: color,
                cursor: 'pointer',
                border: primaryColor === color ? '3px solid #000' : 'none',
              }}
            />
          ))}
        </Space>
      </div>
    );
  };

  // 存储设置
  const StorageSettings = () => (
    <div>
      <Alert
        message="存储空间使用情况"
        description={
          <div style={{ marginTop: 8 }}>
            <Row gutter={16}>
              <Col span={6}>
                <Text type="secondary">文档存储</Text>
                <div><Text strong>12.5 GB</Text> / 50 GB</div>
              </Col>
              <Col span={6}>
                <Text type="secondary">向量数据</Text>
                <div><Text strong>3.2 GB</Text> / 20 GB</div>
              </Col>
              <Col span={6}>
                <Text type="secondary">缓存数据</Text>
                <div><Text strong>856 MB</Text> / 5 GB</div>
              </Col>
              <Col span={6}>
                <Text type="secondary">日志数据</Text>
                <div><Text strong>1.2 GB</Text> / 10 GB</div>
              </Col>
            </Row>
          </div>
        }
        type="info"
        showIcon
        icon={<DatabaseOutlined />}
        style={{ marginBottom: 24 }}
      />

      <Title level={5}>MinIO 对象存储</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="Endpoint">
            <Input defaultValue="http://minio:9000" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="Bucket">
            <Input defaultValue="knowledge-docs" />
          </Form.Item>
        </Col>
      </Row>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="Access Key">
            <Input.Password defaultValue="minioadmin" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="Secret Key">
            <Input.Password defaultValue="minioadmin" />
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>向量数据库 (Milvus)</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="Host">
            <Input defaultValue="milvus" />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="Port">
            <InputNumber defaultValue={19530} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>
      <Form.Item label="Collection Name">
        <Input defaultValue="document_embeddings" />
      </Form.Item>

      <Divider />
      <Title level={5}>数据维护</Title>
      <Space>
        <Button icon={<ReloadOutlined />}>清理缓存</Button>
        <Button icon={<DatabaseOutlined />}>重建索引</Button>
        <Upload>
          <Button icon={<UploadOutlined />}>导入数据</Button>
        </Upload>
      </Space>
    </div>
  );

  // 安全设置
  const SecuritySettings = () => (
    <div>
      <Title level={5}>访问安全</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="启用双因素认证">
            <Switch />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="强制密码复杂度">
            <Switch defaultChecked />
          </Form.Item>
        </Col>
      </Row>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="密码最小长度">
            <InputNumber min={6} max={32} defaultValue={8} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="密码过期天数">
            <InputNumber min={0} max={365} defaultValue={90} style={{ width: '100%' }} addonAfter="天" />
          </Form.Item>
        </Col>
      </Row>

      <Divider />
      <Title level={5}>登录安全</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="登录失败锁定次数">
            <InputNumber min={3} max={10} defaultValue={5} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="锁定时长(分钟)">
            <InputNumber min={5} max={60} defaultValue={15} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="启用验证码">
            <Switch defaultChecked />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="启用IP白名单">
            <Switch />
          </Form.Item>
        </Col>
      </Row>
      <Form.Item label="IP白名单列表">
        <TextArea rows={3} placeholder="每行一个IP地址" disabled />
      </Form.Item>

      <Divider />
      <Title level={5}>API安全</Title>
      <Row gutter={24}>
        <Col span={12}>
          <Form.Item label="启用API速率限制">
            <Switch defaultChecked />
          </Form.Item>
        </Col>
        <Col span={12}>
          <Form.Item label="每分钟请求限制">
            <InputNumber min={10} max={1000} defaultValue={100} style={{ width: '100%' }} />
          </Form.Item>
        </Col>
      </Row>
    </div>
  );

  // 关于页面
  const AboutSettings = () => (
    <div>
      <Card>
        <Row gutter={24} align="middle">
          <Col span={4}>
            <div style={{ 
              width: 80, 
              height: 80, 
              borderRadius: 16,
              background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              fontSize: 32,
              color: '#fff'
            }}>
              <CloudServerOutlined />
            </div>
          </Col>
          <Col span={20}>
            <Title level={3} style={{ marginBottom: 0 }}>企业知识问答平台</Title>
            <Text type="secondary">Enterprise Knowledge QA Platform</Text>
            <div style={{ marginTop: 8 }}>
              <Tag color="blue">v1.0.0</Tag>
              <Tag color="green">稳定版</Tag>
            </div>
          </Col>
        </Row>
      </Card>

      <Card style={{ marginTop: 16 }} title="系统信息">
        <Row gutter={[16, 16]}>
          <Col span={12}>
            <Text type="secondary">系统版本：</Text>
            <Text>1.0.0</Text>
          </Col>
          <Col span={12}>
            <Text type="secondary">发布日期：</Text>
            <Text>2024-01-15</Text>
          </Col>
          <Col span={12}>
            <Text type="secondary">后端框架：</Text>
            <Text>Spring Boot 3.1.5</Text>
          </Col>
          <Col span={12}>
            <Text type="secondary">前端框架：</Text>
            <Text>React 18 + Ant Design 5</Text>
          </Col>
          <Col span={12}>
            <Text type="secondary">数据库：</Text>
            <Text>MySQL 8.0 / Redis 7.0</Text>
          </Col>
          <Col span={12}>
            <Text type="secondary">AI服务：</Text>
            <Text>OpenAI GPT / Milvus</Text>
          </Col>
        </Row>
      </Card>

      <Card style={{ marginTop: 16 }} title="开源许可">
        <Paragraph>
          本系统基于 MIT 许可证开源。您可以自由使用、修改和分发本软件，但需保留原始版权声明。
        </Paragraph>
        <Paragraph>
          <Text type="secondary">
            Copyright © 2024 Enterprise Knowledge Team. All rights reserved.
          </Text>
        </Paragraph>
      </Card>

      <Card style={{ marginTop: 16 }} title="技术支持">
        <Row gutter={16}>
          <Col span={8}>
            <Button type="link" block>📚 使用文档</Button>
          </Col>
          <Col span={8}>
            <Button type="link" block>💬 问题反馈</Button>
          </Col>
          <Col span={8}>
            <Button type="link" block>🔄 检查更新</Button>
          </Col>
        </Row>
      </Card>
    </div>
  );

  const handleSave = async () => {
    setLoading(true);
    try {
      await new Promise((resolve) => setTimeout(resolve, 1000));
      message.success('设置已保存');
    } catch {
      message.error('保存失败');
    } finally {
      setLoading(false);
    }
  };

  const handleReset = () => {
    generalForm.resetFields();
    notificationForm.resetFields();
    aiForm.resetFields();
    message.info('设置已重置');
  };

  const tabItems: TabsProps['items'] = [
    {
      key: 'general',
      label: <span><SettingOutlined /> 通用设置</span>,
      children: <GeneralSettings />,
    },
    {
      key: 'notification',
      label: <span><BellOutlined /> 通知设置</span>,
      children: <NotificationSettings />,
    },
    {
      key: 'ai',
      label: <span><RobotOutlined /> AI 设置</span>,
      children: <AISettings />,
    },
    {
      key: 'theme',
      label: <span><SkinOutlined /> 主题设置</span>,
      children: <ThemeSettings />,
    },
    {
      key: 'storage',
      label: <span><DatabaseOutlined /> 存储设置</span>,
      children: <StorageSettings />,
    },
    {
      key: 'security',
      label: <span><SafetyOutlined /> 安全设置</span>,
      children: <SecuritySettings />,
    },
    {
      key: 'about',
      label: <span><InfoCircleOutlined /> 关于</span>,
      children: <AboutSettings />,
    },
  ];

  return (
    <div className="p-6">
      <Card
        title={
          <span>
            <SettingOutlined className="mr-2" />
            系统设置
          </span>
        }
        extra={
          <Space>
            <Button icon={<ReloadOutlined />} onClick={handleReset}>
              重置
            </Button>
            <Button type="primary" icon={<SaveOutlined />} onClick={handleSave} loading={loading}>
              保存设置
            </Button>
          </Space>
        }
      >
        <Tabs 
          defaultActiveKey="general" 
          tabPosition="left"
          items={tabItems}
          style={{ minHeight: 600 }}
        />
      </Card>
    </div>
  );
};

export default Settings;
