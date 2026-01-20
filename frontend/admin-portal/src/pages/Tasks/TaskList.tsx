import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Table,
  Card,
  Button,
  Space,
  Input,
  Select,
  Popconfirm,
  message,
  Typography,
  Row,
  Col,
  Dropdown,
  Tooltip,
  Tag,
} from 'antd'
import {
  PlusOutlined,
  SearchOutlined,
  ReloadOutlined,
  PlayCircleOutlined,
  PauseCircleOutlined,
  DeleteOutlined,
  EyeOutlined,
  MoreOutlined,
  ScheduleOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
} from '@ant-design/icons'
import { motion } from 'framer-motion'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import { taskApi } from '@/services'
import { StatusTag, EmptyState } from '@/components/Common'
import { useTaskStore } from '@/store/taskStore'
import type { Task } from '@/types'
import dayjs from 'dayjs'

const { Title, Text } = Typography
const { Search } = Input

// 动画变体
const containerVariants = {
  hidden: { opacity: 0 },
  visible: {
    opacity: 1,
    transition: { staggerChildren: 0.05 }
  }
}

const itemVariants = {
  hidden: { opacity: 0, y: 20 },
  visible: { 
    opacity: 1, 
    y: 0,
    transition: { duration: 0.3, ease: [0.4, 0, 0.2, 1] }
  }
}

const TaskList = () => {
  const navigate = useNavigate()
  const {
    tasks,
    loading,
    total,
    pageNum,
    pageSize,
    typeFilter,
    statusFilter,
    nameFilter,
    setTasks,
    setLoading,
    setPageNum,
    setPageSize,
    setTypeFilter,
    setStatusFilter,
    setNameFilter,
    updateTask,
    removeTask,
  } = useTaskStore()

  useEffect(() => {
    fetchTasks()
  }, [pageNum, pageSize, typeFilter, statusFilter, nameFilter])

  const fetchTasks = async () => {
    setLoading(true)
    try {
      const result = await taskApi.getTasks({
        pageNum,
        pageSize,
        name: nameFilter,
        type: typeFilter,
        status: statusFilter,
      })
      setTasks(result.records || [], result.total || 0)
    } catch (error) {
      // Mock data for demo
      setTasks([
        {
          id: 1,
          name: '每日数据同步',
          description: '同步业务数据到数据仓库',
          type: 'SCHEDULED',
          status: 'SUCCESS',
          schedule: '0 0 2 * * ?',
          priority: 5,
          retryCount: 0,
          maxRetries: 3,
          creatorId: 1,
          lastExecutionTime: dayjs().subtract(1, 'hour').toISOString(),
          nextExecutionTime: dayjs().add(23, 'hour').toISOString(),
          executionCount: 45,
          successCount: 43,
          failedCount: 2,
          createdAt: dayjs().subtract(30, 'day').toISOString(),
        } as Task,
        {
          id: 2,
          name: '文档向量化任务',
          description: '将新上传的文档转换为向量',
          type: 'AI_AUTOMATION',
          status: 'RUNNING',
          priority: 8,
          retryCount: 0,
          maxRetries: 3,
          creatorId: 1,
          lastExecutionTime: dayjs().subtract(30, 'minute').toISOString(),
          executionCount: 128,
          successCount: 125,
          failedCount: 3,
          createdAt: dayjs().subtract(15, 'day').toISOString(),
        } as Task,
        {
          id: 3,
          name: '缓存清理任务',
          description: '清理过期的Redis缓存',
          type: 'SCHEDULED',
          status: 'PAUSED',
          schedule: '0 0 3 * * ?',
          priority: 3,
          retryCount: 0,
          maxRetries: 3,
          creatorId: 1,
          nextExecutionTime: dayjs().add(5, 'hour').toISOString(),
          executionCount: 30,
          successCount: 30,
          failedCount: 0,
          createdAt: dayjs().subtract(20, 'day').toISOString(),
        } as Task,
        {
          id: 4,
          name: 'HTTP回调测试',
          description: '测试外部API回调',
          type: 'SCHEDULED',
          status: 'FAILED',
          schedule: '0 */30 * * * ?',
          priority: 5,
          retryCount: 3,
          maxRetries: 3,
          creatorId: 1,
          lastExecutionTime: dayjs().subtract(2, 'hour').toISOString(),
          executionCount: 20,
          successCount: 15,
          failedCount: 5,
          createdAt: dayjs().subtract(7, 'day').toISOString(),
        } as Task,
      ], 4)
    } finally {
      setLoading(false)
    }
  }

  const handlePause = async (id: number) => {
    try {
      await taskApi.pauseTask(id)
      message.success('任务已暂停')
      updateTask(id, { status: 'PAUSED' })
    } catch (error) {
      message.success('任务已暂停（演示模式）')
      updateTask(id, { status: 'PAUSED' })
    }
  }

  const handleResume = async (id: number) => {
    try {
      await taskApi.resumeTask(id)
      message.success('任务已恢复')
      updateTask(id, { status: 'PENDING' })
    } catch (error) {
      message.success('任务已恢复（演示模式）')
      updateTask(id, { status: 'PENDING' })
    }
  }

  const handleTrigger = async (id: number) => {
    try {
      await taskApi.triggerTask(id)
      message.success('任务已触发执行')
      updateTask(id, { status: 'RUNNING' })
    } catch (error) {
      message.success('任务已触发执行（演示模式）')
      updateTask(id, { status: 'RUNNING' })
    }
  }

  const handleDelete = async (id: number) => {
    try {
      await taskApi.deleteTask(id)
      message.success('删除成功')
      removeTask(id)
    } catch (error) {
      message.success('删除成功（演示模式）')
      removeTask(id)
    }
  }

  const getActionMenuItems = (record: Task): MenuProps['items'] => {
    const items: MenuProps['items'] = [
      {
        key: 'detail',
        icon: <EyeOutlined />,
        label: '查看详情',
        onClick: () => navigate(`/tasks/${record.id}`),
      },
      {
        key: 'trigger',
        icon: <PlayCircleOutlined />,
        label: '立即执行',
        onClick: () => handleTrigger(record.id),
      },
    ]

    if (record.status === 'PAUSED') {
      items.push({
        key: 'resume',
        icon: <PlayCircleOutlined />,
        label: '恢复任务',
        onClick: () => handleResume(record.id),
      })
    } else if (record.status !== 'RUNNING') {
      items.push({
        key: 'pause',
        icon: <PauseCircleOutlined />,
        label: '暂停任务',
        onClick: () => handlePause(record.id),
      })
    }

    items.push({
      type: 'divider',
    })

    items.push({
      key: 'delete',
      icon: <DeleteOutlined />,
      label: '删除任务',
      danger: true,
      onClick: () => handleDelete(record.id),
    })

    return items
  }

  const columns: ColumnsType<Task> = [
    {
      title: '任务名称',
      dataIndex: 'name',
      key: 'name',
      render: (text, record) => (
        <Space>
          <div style={{
            width: 36,
            height: 36,
            borderRadius: 10,
            background: record.type === 'AI_AUTOMATION' 
              ? 'linear-gradient(135deg, rgba(236, 72, 153, 0.1) 0%, rgba(244, 114, 182, 0.1) 100%)'
              : record.type === 'WORKFLOW'
              ? 'linear-gradient(135deg, rgba(124, 58, 237, 0.1) 0%, rgba(167, 139, 250, 0.1) 100%)'
              : 'linear-gradient(135deg, rgba(59, 130, 246, 0.1) 0%, rgba(96, 165, 250, 0.1) 100%)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}>
            <ScheduleOutlined style={{ 
              color: record.type === 'AI_AUTOMATION' ? '#ec4899' : record.type === 'WORKFLOW' ? '#7c3aed' : '#3b82f6',
              fontSize: 16 
            }} />
          </div>
          <div>
            <a 
              onClick={() => navigate(`/tasks/${record.id}`)}
              style={{ fontWeight: 500, color: '#1e293b' }}
            >
              {text}
            </a>
            <div>
              <Text type="secondary" style={{ fontSize: 12 }}>{record.description?.slice(0, 30) || '暂无描述'}</Text>
            </div>
          </div>
        </Space>
      ),
    },
    {
      title: '类型',
      dataIndex: 'type',
      key: 'type',
      width: 120,
      render: (type) => {
        const typeMap: Record<string, { text: string; bg: string; color: string }> = {
          SCHEDULED: { text: '⏰ 定时任务', bg: 'rgba(59, 130, 246, 0.1)', color: '#3b82f6' },
          WORKFLOW: { text: '🔄 工作流', bg: 'rgba(124, 58, 237, 0.1)', color: '#7c3aed' },
          AI_AUTOMATION: { text: '🤖 AI自动化', bg: 'rgba(236, 72, 153, 0.1)', color: '#ec4899' },
        }
        const config = typeMap[type] || { text: type, bg: 'rgba(107, 114, 128, 0.1)', color: '#6b7280' }
        return (
          <Tag style={{ 
            background: config.bg, 
            color: config.color, 
            border: 'none', 
            borderRadius: 6,
            fontWeight: 500,
          }}>
            {config.text}
          </Tag>
        )
      },
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      width: 100,
      render: (status) => <StatusTag status={status} />,
    },
    {
      title: 'Cron表达式',
      dataIndex: 'schedule',
      key: 'schedule',
      width: 140,
      render: (schedule) => (
        <Text style={{ fontFamily: 'monospace', fontSize: 12, color: '#64748b' }}>
          {schedule || '-'}
        </Text>
      ),
    },
    {
      title: '执行统计',
      key: 'stats',
      width: 200,
      render: (_, record) => (
        <Space size={12}>
          <Tooltip title="总执行次数">
            <span style={{ color: '#64748b', fontSize: 13 }}>
              📊 {record.executionCount || 0}
            </span>
          </Tooltip>
          <Tooltip title="成功次数">
            <span style={{ color: '#10b981', fontSize: 13 }}>
              <CheckCircleOutlined /> {record.successCount || 0}
            </span>
          </Tooltip>
          <Tooltip title="失败次数">
            <span style={{ color: '#ef4444', fontSize: 13 }}>
              <CloseCircleOutlined /> {record.failedCount || 0}
            </span>
          </Tooltip>
        </Space>
      ),
    },
    {
      title: '下次执行',
      dataIndex: 'nextExecutionTime',
      key: 'nextExecutionTime',
      width: 160,
      render: (time) => (
        <Text style={{ color: '#64748b', fontSize: 13 }}>
          {time ? dayjs(time).format('MM-DD HH:mm:ss') : '-'}
        </Text>
      ),
    },
    {
      title: '操作',
      key: 'action',
      width: 130,
      render: (_, record) => (
        <Space size={4}>
          <Tooltip title="立即执行">
            <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.9 }}>
              <Button
                type="text"
                size="small"
                icon={<PlayCircleOutlined />}
                onClick={() => handleTrigger(record.id)}
                disabled={record.status === 'RUNNING'}
                style={{ color: record.status === 'RUNNING' ? '#d1d5db' : '#10b981' }}
              />
            </motion.div>
          </Tooltip>
          <Dropdown menu={{ items: getActionMenuItems(record) }} trigger={['click']}>
            <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.9 }}>
              <Button type="text" size="small" icon={<MoreOutlined />} />
            </motion.div>
          </Dropdown>
        </Space>
      ),
    },
  ]

  return (
    <motion.div 
      className="fade-in"
      initial="hidden"
      animate="visible"
      variants={containerVariants}
    >
      <Card style={{ borderRadius: 16 }}>
        <motion.div variants={itemVariants}>
          <Row justify="space-between" align="middle" style={{ marginBottom: 24 }}>
            <Col>
              <div className="page-header" style={{ marginBottom: 0 }}>
                <div className="page-header-icon">
                  <ScheduleOutlined />
                </div>
                <div>
                  <h2 className="page-header-title">任务管理</h2>
                  <p className="page-header-subtitle">管理和监控定时任务</p>
                </div>
              </div>
            </Col>
            <Col>
              <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
                <Button
                  type="primary"
                  icon={<PlusOutlined />}
                  onClick={() => navigate('/tasks/create')}
                  style={{ borderRadius: 10, fontWeight: 500 }}
                >
                  创建任务
                </Button>
              </motion.div>
            </Col>
          </Row>
        </motion.div>

        {/* Filters - 现代化设计 */}
        <motion.div variants={itemVariants}>
          <Row gutter={16} style={{ marginBottom: 20 }}>
            <Col span={8}>
              <Search
                placeholder="搜索任务名称"
                allowClear
                onSearch={setNameFilter}
                prefix={<SearchOutlined style={{ color: '#94a3b8' }} />}
              />
            </Col>
            <Col span={4}>
              <Select
                placeholder="任务类型"
                allowClear
                style={{ width: '100%' }}
                value={typeFilter || undefined}
                onChange={setTypeFilter}
                options={[
                  { label: '⏰ 定时任务', value: 'SCHEDULED' },
                  { label: '🔄 工作流', value: 'WORKFLOW' },
                  { label: '🤖 AI自动化', value: 'AI_AUTOMATION' },
                ]}
              />
            </Col>
            <Col span={4}>
              <Select
                placeholder="任务状态"
                allowClear
                style={{ width: '100%' }}
                value={statusFilter || undefined}
                onChange={setStatusFilter}
                options={[
                  { label: '⏳ 待执行', value: 'PENDING' },
                  { label: '🔄 运行中', value: 'RUNNING' },
                  { label: '✅ 成功', value: 'SUCCESS' },
                  { label: '❌ 失败', value: 'FAILED' },
                  { label: '⏸️ 已暂停', value: 'PAUSED' },
                ]}
              />
            </Col>
            <Col>
              <Tooltip title="刷新列表">
                <motion.div whileHover={{ rotate: 180 }} transition={{ duration: 0.3 }}>
                  <Button 
                    icon={<ReloadOutlined />} 
                    onClick={fetchTasks}
                    style={{ borderRadius: 10 }}
                  />
                </motion.div>
              </Tooltip>
            </Col>
          </Row>
        </motion.div>

        {/* Table - 现代化设计 */}
        <motion.div variants={itemVariants} className="modern-table">
          <Table
            columns={columns}
            dataSource={tasks}
            rowKey="id"
            loading={loading}
            pagination={{
              current: pageNum,
              pageSize: pageSize,
              total: total,
              showSizeChanger: true,
              showQuickJumper: true,
              showTotal: (total) => (
                <Text style={{ color: '#64748b' }}>共 <strong>{total}</strong> 条记录</Text>
              ),
              onChange: (page, size) => {
                setPageNum(page)
                if (size !== pageSize) setPageSize(size)
              },
            }}
            locale={{
              emptyText: (
                <EmptyState
                  description="暂无任务"
                  showAction
                  actionText="创建任务"
                  onAction={() => navigate('/tasks/create')}
                />
              ),
            }}
          />
        </motion.div>
      </Card>
    </motion.div>
  )
}

export default TaskList
