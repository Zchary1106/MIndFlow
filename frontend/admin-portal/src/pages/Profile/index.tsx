import { useState, useEffect } from 'react'
import {
  Card,
  Row,
  Col,
  Avatar,
  Typography,
  Descriptions,
  Button,
  Form,
  Input,
  Upload,
  message,
  Tabs,
  Tag,
  Space,
  Divider,
  Timeline,
  Statistic,
  Modal,
  List,
  Spin,
} from 'antd'
import {
  UserOutlined,
  MailOutlined,
  PhoneOutlined,
  EditOutlined,
  CameraOutlined,
  SafetyOutlined,
  HistoryOutlined,
  LoadingOutlined,
  TrophyOutlined,
  FileTextOutlined,
  QuestionCircleOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
} from '@ant-design/icons'
import type { UploadProps } from 'antd'
import { useAuthStore } from '@/store/authStore'
import { userApi } from '@/services/userApi'
import dayjs from 'dayjs'

const { Title, Text, Paragraph } = Typography
const { TabPane } = Tabs

interface UserStats {
  documentsUploaded: number
  questionsAsked: number
  tasksCreated: number
  loginDays: number
}

interface ActivityLog {
  id: number
  action: string
  description: string
  time: string
  icon: React.ReactNode
  color: string
}

const Profile = () => {
  const { user, updateUser } = useAuthStore()
  const [editModalVisible, setEditModalVisible] = useState(false)
  const [passwordModalVisible, setPasswordModalVisible] = useState(false)
  const [loading, setLoading] = useState(false)
  const [avatarLoading, setAvatarLoading] = useState(false)
  const [form] = Form.useForm()
  const [passwordForm] = Form.useForm()

  // Mock user stats
  const [stats] = useState<UserStats>({
    documentsUploaded: 45,
    questionsAsked: 128,
    tasksCreated: 23,
    loginDays: 89,
  })

  // Mock activity logs
  const [activities] = useState<ActivityLog[]>([
    {
      id: 1,
      action: '上传文档',
      description: '上传了 "产品需求文档v2.0.pdf"',
      time: dayjs().subtract(1, 'hour').format('YYYY-MM-DD HH:mm'),
      icon: <FileTextOutlined />,
      color: '#1677ff',
    },
    {
      id: 2,
      action: '知识问答',
      description: '提问了 "如何配置系统参数?"',
      time: dayjs().subtract(3, 'hour').format('YYYY-MM-DD HH:mm'),
      icon: <QuestionCircleOutlined />,
      color: '#52c41a',
    },
    {
      id: 3,
      action: '创建任务',
      description: '创建了定时任务 "每日数据备份"',
      time: dayjs().subtract(1, 'day').format('YYYY-MM-DD HH:mm'),
      icon: <ClockCircleOutlined />,
      color: '#722ed1',
    },
    {
      id: 4,
      action: '登录系统',
      description: '从 192.168.1.100 登录系统',
      time: dayjs().subtract(1, 'day').format('YYYY-MM-DD HH:mm'),
      icon: <CheckCircleOutlined />,
      color: '#13c2c2',
    },
    {
      id: 5,
      action: '修改密码',
      description: '成功修改登录密码',
      time: dayjs().subtract(3, 'day').format('YYYY-MM-DD HH:mm'),
      icon: <SafetyOutlined />,
      color: '#fa8c16',
    },
  ])

  // Handle profile edit
  const handleEditProfile = async (values: any) => {
    setLoading(true)
    try {
      await new Promise(resolve => setTimeout(resolve, 1000))
      message.success('个人信息更新成功')
      setEditModalVisible(false)
    } catch (error) {
      message.error('更新失败，请重试')
    } finally {
      setLoading(false)
    }
  }

  // Handle password change
  const handleChangePassword = async (values: any) => {
    if (values.newPassword !== values.confirmPassword) {
      message.error('两次输入的密码不一致')
      return
    }
    setLoading(true)
    try {
      await new Promise(resolve => setTimeout(resolve, 1000))
      message.success('密码修改成功')
      setPasswordModalVisible(false)
      passwordForm.resetFields()
    } catch (error) {
      message.error('密码修改失败')
    } finally {
      setLoading(false)
    }
  }

  // Handle avatar upload
  const handleAvatarUpload = async (file: File) => {
    const isImage = file.type.startsWith('image/')
    if (!isImage) {
      message.error('只能上传图片文件')
      return false
    }
    const isLt2M = file.size / 1024 / 1024 < 2
    if (!isLt2M) {
      message.error('图片大小不能超过 2MB')
      return false
    }

    setAvatarLoading(true)
    try {
      const response = await userApi.uploadAvatar(file)
      updateUser({ avatar: response.avatarUrl })
      message.success('头像上传成功')
    } catch (error) {
      // Demo mode: use local preview
      const reader = new FileReader()
      reader.onload = (e) => {
        const avatarUrl = e.target?.result as string
        updateUser({ avatar: avatarUrl })
        message.success('头像更新成功（本地预览）')
      }
      reader.readAsDataURL(file)
    } finally {
      setAvatarLoading(false)
    }
    return false
  }

  // Avatar upload props
  const uploadProps: UploadProps = {
    name: 'avatar',
    showUploadList: false,
    accept: 'image/*',
    beforeUpload: handleAvatarUpload,
  }

  return (
    <div className="fade-in">
      <Row gutter={[24, 24]}>
        {/* Left: Profile Card */}
        <Col xs={24} lg={8}>
          <Card>
            <div style={{ textAlign: 'center', marginBottom: 24 }}>
              <div style={{ position: 'relative', display: 'inline-block' }}>
                <Spin spinning={avatarLoading} indicator={<LoadingOutlined style={{ fontSize: 24 }} spin />}>
                  <Avatar
                    size={120}
                    src={user?.avatar}
                    icon={<UserOutlined />}
                    style={{ backgroundColor: '#1677ff' }}
                  />
                </Spin>
                <Upload {...uploadProps}>
                  <Button
                    type="primary"
                    shape="circle"
                    icon={avatarLoading ? <LoadingOutlined /> : <CameraOutlined />}
                    size="small"
                    disabled={avatarLoading}
                    title="点击上传新头像"
                    style={{
                      position: 'absolute',
                      bottom: 0,
                      right: 0,
                    }}
                  />
                </Upload>
              </div>
              <div style={{ marginTop: 8 }}>
                <Text type="secondary" style={{ fontSize: 12 }}>
                  点击相机图标更换头像
                </Text>
              </div>
              <Title level={4} style={{ marginTop: 16, marginBottom: 4 }}>
                {user?.nickname || user?.username || '用户'}
              </Title>
              <Text type="secondary">@{user?.username || 'username'}</Text>
              <div style={{ marginTop: 12 }}>
                {(user?.roles || ['USER']).map((role: string) => (
                  <Tag key={role} color={role === 'ADMIN' ? 'red' : 'blue'}>
                    {role === 'ADMIN' ? '管理员' : '普通用户'}
                  </Tag>
                ))}
              </div>
            </div>

            <Divider />

            <Descriptions column={1} size="small">
              <Descriptions.Item label={<><MailOutlined /> 邮箱</>}>
                {user?.email || 'user@example.com'}
              </Descriptions.Item>
              <Descriptions.Item label={<><PhoneOutlined /> 手机</>}>
                138****8888
              </Descriptions.Item>
              <Descriptions.Item label={<><ClockCircleOutlined /> 注册时间</>}>
                2024-01-15
              </Descriptions.Item>
              <Descriptions.Item label={<><CheckCircleOutlined /> 最后登录</>}>
                {dayjs().format('YYYY-MM-DD HH:mm')}
              </Descriptions.Item>
            </Descriptions>

            <Divider />

            <Space direction="vertical" style={{ width: '100%' }}>
              <Button
                block
                icon={<EditOutlined />}
                onClick={() => {
                  form.setFieldsValue({
                    nickname: user?.nickname || '',
                    email: user?.email || '',
                    phone: '13888888888',
                    bio: '',
                  })
                  setEditModalVisible(true)
                }}
              >
                编辑资料
              </Button>
              <Button
                block
                icon={<SafetyOutlined />}
                onClick={() => setPasswordModalVisible(true)}
              >
                修改密码
              </Button>
            </Space>
          </Card>

          {/* Stats Card */}
          <Card style={{ marginTop: 24 }} title={<><TrophyOutlined /> 使用统计</>}>
            <Row gutter={[16, 16]}>
              <Col span={12}>
                <Statistic
                  title="上传文档"
                  value={stats.documentsUploaded}
                  suffix="份"
                  valueStyle={{ color: '#1677ff' }}
                />
              </Col>
              <Col span={12}>
                <Statistic
                  title="提问次数"
                  value={stats.questionsAsked}
                  suffix="次"
                  valueStyle={{ color: '#52c41a' }}
                />
              </Col>
              <Col span={12}>
                <Statistic
                  title="创建任务"
                  value={stats.tasksCreated}
                  suffix="个"
                  valueStyle={{ color: '#722ed1' }}
                />
              </Col>
              <Col span={12}>
                <Statistic
                  title="登录天数"
                  value={stats.loginDays}
                  suffix="天"
                  valueStyle={{ color: '#fa8c16' }}
                />
              </Col>
            </Row>
          </Card>
        </Col>

        {/* Right: Activity and Details */}
        <Col xs={24} lg={16}>
          <Card>
            <Tabs defaultActiveKey="activity">
              <TabPane
                tab={<span><HistoryOutlined />活动记录</span>}
                key="activity"
              >
                <Timeline style={{ marginTop: 16 }}>
                  {activities.map((activity) => (
                    <Timeline.Item
                      key={activity.id}
                      color={activity.color}
                      dot={activity.icon}
                    >
                      <div>
                        <Text strong>{activity.action}</Text>
                        <Text type="secondary" style={{ marginLeft: 8, fontSize: 12 }}>
                          {activity.time}
                        </Text>
                      </div>
                      <Text type="secondary">{activity.description}</Text>
                    </Timeline.Item>
                  ))}
                </Timeline>
                <div style={{ textAlign: 'center', marginTop: 16 }}>
                  <Button type="link">查看更多</Button>
                </div>
              </TabPane>

              <TabPane
                tab={<span><SafetyOutlined />安全设置</span>}
                key="security"
              >
                <List
                  itemLayout="horizontal"
                  dataSource={[
                    {
                      title: '登录密码',
                      description: '已设置，建议定期更换密码以保障账户安全',
                      action: <Button type="link" onClick={() => setPasswordModalVisible(true)}>修改</Button>,
                      status: <Tag color="green">已设置</Tag>,
                    },
                    {
                      title: '手机绑定',
                      description: '已绑定手机号 138****8888',
                      action: <Button type="link">更换</Button>,
                      status: <Tag color="green">已绑定</Tag>,
                    },
                    {
                      title: '邮箱绑定',
                      description: '已绑定邮箱 u***@example.com',
                      action: <Button type="link">更换</Button>,
                      status: <Tag color="green">已绑定</Tag>,
                    },
                    {
                      title: '两步验证',
                      description: '开启两步验证后，登录时需要验证码',
                      action: <Button type="link">开启</Button>,
                      status: <Tag color="orange">未开启</Tag>,
                    },
                    {
                      title: '登录设备',
                      description: '管理已登录的设备，可以强制下线可疑设备',
                      action: <Button type="link">管理</Button>,
                      status: <Tag color="blue">3 台设备</Tag>,
                    },
                  ]}
                  renderItem={(item) => (
                    <List.Item actions={[item.action]}>
                      <List.Item.Meta
                        title={<Space>{item.title} {item.status}</Space>}
                        description={item.description}
                      />
                    </List.Item>
                  )}
                />
              </TabPane>

              <TabPane
                tab={<span><FileTextOutlined />我的文档</span>}
                key="documents"
              >
                <List
                  itemLayout="horizontal"
                  dataSource={[
                    { title: '产品需求文档v2.0.pdf', size: '2.3 MB', time: '2024-12-08' },
                    { title: '技术方案设计.docx', size: '1.1 MB', time: '2024-12-07' },
                    { title: '用户手册.md', size: '256 KB', time: '2024-12-05' },
                    { title: '接口文档.json', size: '128 KB', time: '2024-12-03' },
                    { title: '测试报告.xlsx', size: '512 KB', time: '2024-12-01' },
                  ]}
                  renderItem={(item) => (
                    <List.Item
                      actions={[
                        <Button type="link" size="small">下载</Button>,
                        <Button type="link" size="small" danger>删除</Button>,
                      ]}
                    >
                      <List.Item.Meta
                        avatar={<FileTextOutlined style={{ fontSize: 24, color: '#1677ff' }} />}
                        title={item.title}
                        description={`${item.size} · ${item.time}`}
                      />
                    </List.Item>
                  )}
                />
              </TabPane>
            </Tabs>
          </Card>
        </Col>
      </Row>

      {/* Edit Profile Modal */}
      <Modal
        title="编辑个人资料"
        open={editModalVisible}
        onCancel={() => setEditModalVisible(false)}
        footer={null}
      >
        <Form
          form={form}
          layout="vertical"
          onFinish={handleEditProfile}
        >
          <Form.Item
            name="nickname"
            label="昵称"
            rules={[{ required: true, message: '请输入昵称' }]}
          >
            <Input placeholder="请输入昵称" />
          </Form.Item>
          <Form.Item
            name="email"
            label="邮箱"
            rules={[
              { required: true, message: '请输入邮箱' },
              { type: 'email', message: '请输入有效的邮箱地址' },
            ]}
          >
            <Input placeholder="请输入邮箱" />
          </Form.Item>
          <Form.Item name="phone" label="手机号">
            <Input placeholder="请输入手机号" />
          </Form.Item>
          <Form.Item name="bio" label="个人简介">
            <Input.TextArea rows={3} placeholder="介绍一下自己吧" />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" loading={loading}>
                保存
              </Button>
              <Button onClick={() => setEditModalVisible(false)}>
                取消
              </Button>
            </Space>
          </Form.Item>
        </Form>
      </Modal>

      {/* Change Password Modal */}
      <Modal
        title="修改密码"
        open={passwordModalVisible}
        onCancel={() => setPasswordModalVisible(false)}
        footer={null}
      >
        <Form
          form={passwordForm}
          layout="vertical"
          onFinish={handleChangePassword}
        >
          <Form.Item
            name="oldPassword"
            label="当前密码"
            rules={[{ required: true, message: '请输入当前密码' }]}
          >
            <Input.Password placeholder="请输入当前密码" />
          </Form.Item>
          <Form.Item
            name="newPassword"
            label="新密码"
            rules={[
              { required: true, message: '请输入新密码' },
              { min: 6, message: '密码长度至少6位' },
            ]}
          >
            <Input.Password placeholder="请输入新密码" />
          </Form.Item>
          <Form.Item
            name="confirmPassword"
            label="确认密码"
            rules={[
              { required: true, message: '请确认新密码' },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) {
                    return Promise.resolve()
                  }
                  return Promise.reject(new Error('两次输入的密码不一致'))
                },
              }),
            ]}
          >
            <Input.Password placeholder="请再次输入新密码" />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" loading={loading}>
                确认修改
              </Button>
              <Button onClick={() => setPasswordModalVisible(false)}>
                取消
              </Button>
            </Space>
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}

export default Profile
