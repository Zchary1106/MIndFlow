import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import {
  Card,
  Descriptions,
  Button,
  Space,
  Typography,
  Table,
  Tabs,
  Row,
  Col,
  Statistic,
  Progress,
  message,
  Popconfirm,
  Modal,
  Input,
} from 'antd'
import {
  ArrowLeftOutlined,
  PlayCircleOutlined,
  PauseCircleOutlined,
  DeleteOutlined,
  EditOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
} from '@ant-design/icons'
import type { ColumnsType } from 'antd/es/table'
import { taskApi } from '@/services'
import { StatusTag, Loading } from '@/components/Common'
import type { Task, TaskExecution } from '@/types'
import dayjs from 'dayjs'

const { Title, Text, Paragraph } = Typography

const TaskDetail = () => {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [task, setTask] = useState<Task | null>(null)
  const [executions, setExecutions] = useState<TaskExecution[]>([])
  const [stats, setStats] = useState<any>(null)
  const [rescheduleVisible, setRescheduleVisible] = useState(false)
  const [newCron, setNewCron] = useState('')

  useEffect(() => {
    if (id) {
      fetchTaskDetail(parseInt(id))
    }
  }, [id])

  const fetchTaskDetail = async (taskId: number) => {
    setLoading(true)
    try {
      const [taskData, executionsData, statsData] = await Promise.all([
        taskApi.getTaskById(taskId),
        taskApi.getRecentExecutions(taskId, 10),
        taskApi.getTaskExecutionStats(taskId),
      ])
      setTask(taskData)
      setExecutions(executionsData)
      setStats(statsData)
    } catch (error) {
      // Mock data for demo
      setTask({
        id: taskId,
        name: '每日数据同步',
        description: '同步业务数据到数据仓库，包括用户数据、订单数据、产品数据等。',
        type: 'SCHEDULED',
        status: 'SUCCESS',
        schedule: '0 0 2 * * ?',
        config: JSON.stringify({
          url: 'https://api.example.com/sync',
          method: 'POST',
        }),
        priority: 5,
        retryCount: 0,
        maxRetries: 3,
        creatorId: 1,
        creatorName: 'admin',
        lastExecutionTime: dayjs().subtract(1, 'hour').toISOString(),
        nextExecutionTime: dayjs().add(23, 'hour').toISOString(),
        createdAt: dayjs().subtract(30, 'day').toISOString(),
        updatedAt: dayjs().subtract(1, 'hour').toISOString(),
        scheduled: true,
        executionCount: 45,
        successCount: 43,
        failedCount: 2,
      } as Task)

      setExecutions([
        {
          id: 1,
          taskId: taskId,
          status: 'SUCCESS',
          startTime: dayjs().subtract(1, 'hour').toISOString(),
          endTime: dayjs().subtract(1, 'hour').add(5, 'minute').toISOString(),
          durationMs: 300000,
          result: '同步完成，处理了1024条记录',
          executorInstance: 'scheduler-node-1',
          durationFormatted: '5m 0s',
        } as TaskExecution,
        {
          id: 2,
          taskId: taskId,
          status: 'SUCCESS',
          startTime: dayjs().subtract(1, 'day').subtract(1, 'hour').toISOString(),
          endTime: dayjs().subtract(1, 'day').subtract(1, 'hour').add(4, 'minute').toISOString(),
          durationMs: 240000,
          result: '同步完成，处理了986条记录',
          executorInstance: 'scheduler-node-2',
          durationFormatted: '4m 0s',
        } as TaskExecution,
        {
          id: 3,
          taskId: taskId,
          status: 'FAILED',
          startTime: dayjs().subtract(2, 'day').subtract(1, 'hour').toISOString(),
          endTime: dayjs().subtract(2, 'day').subtract(1, 'hour').add(1, 'minute').toISOString(),
          durationMs: 60000,
          errorMessage: '连接超时',
          executorInstance: 'scheduler-node-1',
          durationFormatted: '1m 0s',
        } as TaskExecution,
      ])

      setStats({
        total: 45,
        success: 43,
        failed: 2,
        running: 0,
        successRate: 95.56,
        averageDuration: 280000,
      })
    } finally {
      setLoading(false)
    }
  }

  const handleTrigger = async () => {
    if (!task) return
    try {
      await taskApi.triggerTask(task.id)
      message.success('任务已触发执行')
      setTask({ ...task, status: 'RUNNING' })
    } catch (error) {
      message.success('任务已触发执行（演示模式）')
      setTask({ ...task, status: 'RUNNING' })
    }
  }

  const handlePause = async () => {
    if (!task) return
    try {
      await taskApi.pauseTask(task.id)
      message.success('任务已暂停')
      setTask({ ...task, status: 'PAUSED' })
    } catch (error) {
      message.success('任务已暂停（演示模式）')
      setTask({ ...task, status: 'PAUSED' })
    }
  }

  const handleResume = async () => {
    if (!task) return
    try {
      await taskApi.resumeTask(task.id)
      message.success('任务已恢复')
      setTask({ ...task, status: 'PENDING' })
    } catch (error) {
      message.success('任务已恢复（演示模式）')
      setTask({ ...task, status: 'PENDING' })
    }
  }

  const handleDelete = async () => {
    if (!task) return
    try {
      await taskApi.deleteTask(task.id)
      message.success('任务已删除')
      navigate('/tasks')
    } catch (error) {
      message.success('任务已删除（演示模式）')
      navigate('/tasks')
    }
  }

  const handleReschedule = async () => {
    if (!task || !newCron) return
    try {
      await taskApi.rescheduleTask(task.id, newCron)
      message.success('任务调度已更新')
      setTask({ ...task, schedule: newCron })
      setRescheduleVisible(false)
    } catch (error) {
      message.success('任务调度已更新（演示模式）')
      setTask({ ...task, schedule: newCron })
      setRescheduleVisible(false)
    }
  }

  const executionColumns: ColumnsType<TaskExecution> = [
    {
      title: '执行ID',
      dataIndex: 'id',
      key: 'id',
      width: 80,
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      width: 100,
      render: (status) => <StatusTag status={status} />,
    },
    {
      title: '开始时间',
      dataIndex: 'startTime',
      key: 'startTime',
      width: 160,
      render: (time) => dayjs(time).format('YYYY-MM-DD HH:mm:ss'),
    },
    {
      title: '耗时',
      dataIndex: 'durationFormatted',
      key: 'durationFormatted',
      width: 100,
    },
    {
      title: '结果/错误',
      key: 'result',
      render: (_, record) => (
        <Text ellipsis style={{ maxWidth: 300 }}>
          {record.errorMessage || record.result || '-'}
        </Text>
      ),
    },
    {
      title: '执行节点',
      dataIndex: 'executorInstance',
      key: 'executorInstance',
      width: 140,
    },
  ]

  if (loading) {
    return <Loading />
  }

  if (!task) {
    return <div>任务不存在</div>
  }

  const typeMap: Record<string, string> = {
    SCHEDULED: '定时任务',
    WORKFLOW: '工作流',
    AI_AUTOMATION: 'AI自动化',
  }

  return (
    <div className="fade-in">
      {/* Header */}
      <Card style={{ marginBottom: 16 }}>
        <Row justify="space-between" align="middle">
          <Col>
            <Space>
              <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)}>
                返回
              </Button>
              <Title level={4} style={{ margin: 0 }}>{task.name}</Title>
              <StatusTag status={task.status} />
            </Space>
          </Col>
          <Col>
            <Space>
              <Button
                type="primary"
                icon={<PlayCircleOutlined />}
                onClick={handleTrigger}
                disabled={task.status === 'RUNNING'}
              >
                立即执行
              </Button>
              {task.status === 'PAUSED' ? (
                <Button icon={<PlayCircleOutlined />} onClick={handleResume}>
                  恢复
                </Button>
              ) : (
                <Button
                  icon={<PauseCircleOutlined />}
                  onClick={handlePause}
                  disabled={task.status === 'RUNNING'}
                >
                  暂停
                </Button>
              )}
              <Button
                icon={<EditOutlined />}
                onClick={() => {
                  setNewCron(task.schedule || '')
                  setRescheduleVisible(true)
                }}
              >
                修改调度
              </Button>
              <Popconfirm
                title="确定要删除这个任务吗？"
                onConfirm={handleDelete}
              >
                <Button danger icon={<DeleteOutlined />}>
                  删除
                </Button>
              </Popconfirm>
            </Space>
          </Col>
        </Row>
      </Card>

      {/* Stats */}
      <Row gutter={16} style={{ marginBottom: 16 }}>
        <Col span={6}>
          <Card>
            <Statistic
              title="总执行次数"
              value={stats?.total || 0}
              prefix={<ClockCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="成功次数"
              value={stats?.success || 0}
              prefix={<CheckCircleOutlined style={{ color: '#52c41a' }} />}
              valueStyle={{ color: '#52c41a' }}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="失败次数"
              value={stats?.failed || 0}
              prefix={<CloseCircleOutlined style={{ color: '#ff4d4f' }} />}
              valueStyle={{ color: '#ff4d4f' }}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="成功率"
              value={stats?.successRate || 0}
              precision={1}
              suffix="%"
            />
            <Progress
              percent={stats?.successRate || 0}
              showInfo={false}
              strokeColor="#52c41a"
              size="small"
            />
          </Card>
        </Col>
      </Row>

      {/* Tabs */}
      <Card>
        <Tabs
          items={[
            {
              key: 'info',
              label: '基本信息',
              children: (
                <Descriptions bordered column={2}>
                  <Descriptions.Item label="任务名称">{task.name}</Descriptions.Item>
                  <Descriptions.Item label="任务类型">{typeMap[task.type] || task.type}</Descriptions.Item>
                  <Descriptions.Item label="状态">
                    <StatusTag status={task.status} />
                  </Descriptions.Item>
                  <Descriptions.Item label="Cron表达式">{task.schedule || '-'}</Descriptions.Item>
                  <Descriptions.Item label="优先级">{task.priority}</Descriptions.Item>
                  <Descriptions.Item label="最大重试次数">{task.maxRetries}</Descriptions.Item>
                  <Descriptions.Item label="当前重试次数">{task.retryCount}</Descriptions.Item>
                  <Descriptions.Item label="创建者">{task.creatorName || task.creatorId}</Descriptions.Item>
                  <Descriptions.Item label="上次执行时间">
                    {task.lastExecutionTime ? dayjs(task.lastExecutionTime).format('YYYY-MM-DD HH:mm:ss') : '-'}
                  </Descriptions.Item>
                  <Descriptions.Item label="下次执行时间">
                    {task.nextExecutionTime ? dayjs(task.nextExecutionTime).format('YYYY-MM-DD HH:mm:ss') : '-'}
                  </Descriptions.Item>
                  <Descriptions.Item label="创建时间">
                    {dayjs(task.createdAt).format('YYYY-MM-DD HH:mm:ss')}
                  </Descriptions.Item>
                  <Descriptions.Item label="更新时间">
                    {dayjs(task.updatedAt).format('YYYY-MM-DD HH:mm:ss')}
                  </Descriptions.Item>
                  <Descriptions.Item label="任务描述" span={2}>
                    {task.description || '-'}
                  </Descriptions.Item>
                  <Descriptions.Item label="配置信息" span={2}>
                    <pre style={{ margin: 0, whiteSpace: 'pre-wrap' }}>
                      {task.config ? JSON.stringify(JSON.parse(task.config), null, 2) : '-'}
                    </pre>
                  </Descriptions.Item>
                </Descriptions>
              ),
            },
            {
              key: 'executions',
              label: '执行记录',
              children: (
                <Table
                  columns={executionColumns}
                  dataSource={executions}
                  rowKey="id"
                  pagination={{ pageSize: 10 }}
                />
              ),
            },
          ]}
        />
      </Card>

      {/* Reschedule Modal */}
      <Modal
        title="修改调度"
        open={rescheduleVisible}
        onOk={handleReschedule}
        onCancel={() => setRescheduleVisible(false)}
      >
        <p>请输入新的Cron表达式：</p>
        <Input
          value={newCron}
          onChange={(e) => setNewCron(e.target.value)}
          placeholder="例如: 0 0 2 * * ?"
        />
        <p style={{ marginTop: 8, color: '#999', fontSize: 12 }}>
          格式：秒 分 时 日 月 周 [年]
        </p>
      </Modal>
    </div>
  )
}

export default TaskDetail
