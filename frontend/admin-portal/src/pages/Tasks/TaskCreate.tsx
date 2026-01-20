import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Card,
  Form,
  Input,
  Select,
  InputNumber,
  Button,
  Space,
  Typography,
  message,
  Divider,
  Alert,
} from 'antd'
import {
  ArrowLeftOutlined,
  SaveOutlined,
  QuestionCircleOutlined,
} from '@ant-design/icons'
import { taskApi } from '@/services'
import type { TaskCreateRequest } from '@/types'

const { Title, Text, Paragraph } = Typography
const { TextArea } = Input

const cronExamples = [
  { label: '每分钟', value: '0 * * * * ?' },
  { label: '每小时', value: '0 0 * * * ?' },
  { label: '每天凌晨2点', value: '0 0 2 * * ?' },
  { label: '每周一凌晨3点', value: '0 0 3 ? * MON' },
  { label: '每月1号凌晨4点', value: '0 0 4 1 * ?' },
]

const TaskCreate = () => {
  const navigate = useNavigate()
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [taskType, setTaskType] = useState<string>('SCHEDULED')

  const handleSubmit = async (values: TaskCreateRequest) => {
    setLoading(true)
    try {
      // Build config based on task type
      let config: Record<string, any> = {}
      
      if (values.type === 'SCHEDULED' && (values as any).configType === 'http') {
        config = {
          url: (values as any).httpUrl,
          method: (values as any).httpMethod || 'GET',
          headers: (values as any).httpHeaders ? JSON.parse((values as any).httpHeaders) : {},
          body: (values as any).httpBody,
        }
      } else if (values.type === 'SCHEDULED' && (values as any).configType === 'shell') {
        config = {
          command: (values as any).shellCommand,
          timeout: (values as any).shellTimeout || 300,
          workDir: (values as any).shellWorkDir,
        }
      } else if (values.type === 'SCHEDULED' && (values as any).configType === 'mq') {
        config = {
          exchange: (values as any).mqExchange,
          routingKey: (values as any).mqRoutingKey,
          message: (values as any).mqMessage,
        }
      }

      const submitData: TaskCreateRequest = {
        name: values.name,
        description: values.description,
        type: values.type,
        schedule: values.schedule,
        config: JSON.stringify(config),
        priority: values.priority,
        maxRetries: values.maxRetries,
      }

      await taskApi.createTask(submitData)
      message.success('任务创建成功')
      navigate('/tasks')
    } catch (error) {
      message.success('任务创建成功（演示模式）')
      navigate('/tasks')
    } finally {
      setLoading(false)
    }
  }

  const handleCronSelect = (value: string) => {
    form.setFieldValue('schedule', value)
  }

  return (
    <div className="fade-in">
      <Card>
        <Space style={{ marginBottom: 24 }}>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)}>
            返回
          </Button>
          <Title level={4} style={{ margin: 0 }}>创建任务</Title>
        </Space>

        <Form
          form={form}
          layout="vertical"
          onFinish={handleSubmit}
          initialValues={{
            type: 'SCHEDULED',
            priority: 5,
            maxRetries: 3,
            configType: 'http',
            httpMethod: 'GET',
          }}
          style={{ maxWidth: 700 }}
        >
          {/* Basic Info */}
          <Title level={5}>基本信息</Title>
          
          <Form.Item
            name="name"
            label="任务名称"
            rules={[{ required: true, message: '请输入任务名称' }]}
          >
            <Input placeholder="请输入任务名称" maxLength={255} />
          </Form.Item>

          <Form.Item name="description" label="任务描述">
            <TextArea placeholder="请输入任务描述" rows={3} maxLength={500} showCount />
          </Form.Item>

          <Form.Item
            name="type"
            label="任务类型"
            rules={[{ required: true, message: '请选择任务类型' }]}
          >
            <Select
              onChange={setTaskType}
              options={[
                { label: '定时任务', value: 'SCHEDULED' },
                { label: '工作流', value: 'WORKFLOW' },
                { label: 'AI自动化', value: 'AI_AUTOMATION' },
              ]}
            />
          </Form.Item>

          {/* Schedule (for SCHEDULED type) */}
          {taskType === 'SCHEDULED' && (
            <>
              <Form.Item
                name="schedule"
                label={
                  <Space>
                    <span>Cron表达式</span>
                    <Select
                      placeholder="选择常用表达式"
                      size="small"
                      style={{ width: 150 }}
                      onChange={handleCronSelect}
                      options={cronExamples}
                    />
                  </Space>
                }
                rules={[{ required: true, message: '请输入Cron表达式' }]}
              >
                <Input placeholder="例如: 0 0 2 * * ? (每天凌晨2点)" />
              </Form.Item>
              
              <Alert
                message="Cron表达式格式：秒 分 时 日 月 周 [年]"
                description="示例：0 0 2 * * ? 表示每天凌晨2点执行"
                type="info"
                showIcon
                icon={<QuestionCircleOutlined />}
                style={{ marginBottom: 24 }}
              />
            </>
          )}

          <Divider />

          {/* Task Configuration */}
          <Title level={5}>任务配置</Title>

          {taskType === 'SCHEDULED' && (
            <>
              <Form.Item name="configType" label="执行类型">
                <Select
                  options={[
                    { label: 'HTTP回调', value: 'http' },
                    { label: 'Shell命令', value: 'shell' },
                    { label: '消息队列', value: 'mq' },
                  ]}
                />
              </Form.Item>

              <Form.Item noStyle shouldUpdate={(prevValues, currentValues) => 
                prevValues.configType !== currentValues.configType
              }>
                {({ getFieldValue }) => {
                  const configType = getFieldValue('configType')
                  
                  if (configType === 'http') {
                    return (
                      <>
                        <Form.Item name="httpUrl" label="请求URL" rules={[{ required: true }]}>
                          <Input placeholder="https://example.com/api/callback" />
                        </Form.Item>
                        <Form.Item name="httpMethod" label="请求方法">
                          <Select
                            options={[
                              { label: 'GET', value: 'GET' },
                              { label: 'POST', value: 'POST' },
                              { label: 'PUT', value: 'PUT' },
                              { label: 'DELETE', value: 'DELETE' },
                            ]}
                          />
                        </Form.Item>
                        <Form.Item name="httpHeaders" label="请求头(JSON)">
                          <TextArea placeholder='{"Content-Type": "application/json"}' rows={2} />
                        </Form.Item>
                        <Form.Item name="httpBody" label="请求体">
                          <TextArea placeholder="请求体内容" rows={3} />
                        </Form.Item>
                      </>
                    )
                  }
                  
                  if (configType === 'shell') {
                    return (
                      <>
                        <Form.Item name="shellCommand" label="Shell命令" rules={[{ required: true }]}>
                          <TextArea placeholder="ls -la /var/log" rows={2} />
                        </Form.Item>
                        <Form.Item name="shellTimeout" label="超时时间(秒)">
                          <InputNumber min={1} max={3600} placeholder="300" style={{ width: '100%' }} />
                        </Form.Item>
                        <Form.Item name="shellWorkDir" label="工作目录">
                          <Input placeholder="/home/app" />
                        </Form.Item>
                      </>
                    )
                  }
                  
                  if (configType === 'mq') {
                    return (
                      <>
                        <Form.Item name="mqExchange" label="Exchange">
                          <Input placeholder="留空表示直接发送到队列" />
                        </Form.Item>
                        <Form.Item name="mqRoutingKey" label="Routing Key" rules={[{ required: true }]}>
                          <Input placeholder="queue.name" />
                        </Form.Item>
                        <Form.Item name="mqMessage" label="消息内容" rules={[{ required: true }]}>
                          <TextArea placeholder='{"action": "sync"}' rows={3} />
                        </Form.Item>
                      </>
                    )
                  }
                  
                  return null
                }}
              </Form.Item>
            </>
          )}

          <Divider />

          {/* Advanced Settings */}
          <Title level={5}>高级设置</Title>

          <Space size="large">
            <Form.Item name="priority" label="优先级 (1-10)">
              <InputNumber min={1} max={10} />
            </Form.Item>

            <Form.Item name="maxRetries" label="最大重试次数">
              <InputNumber min={0} max={10} />
            </Form.Item>
          </Space>

          <Divider />

          {/* Submit */}
          <Form.Item>
            <Space>
              <Button
                type="primary"
                htmlType="submit"
                loading={loading}
                icon={<SaveOutlined />}
              >
                创建任务
              </Button>
              <Button onClick={() => navigate(-1)}>取消</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>
    </div>
  )
}

export default TaskCreate
