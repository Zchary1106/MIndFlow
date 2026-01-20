import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { 
  Row, Col, Card, Statistic, Table, Typography, Space, Progress, 
  Button, Modal, message, Dropdown, Tooltip, Spin, Divider, Tag 
} from 'antd'
import {
  FileTextOutlined,
  QuestionCircleOutlined,
  ScheduleOutlined,
  CheckCircleOutlined,
  ClockCircleOutlined,
  RiseOutlined,
  ThunderboltOutlined,
  FileSearchOutlined,
  BarChartOutlined,
  RobotOutlined,
  PlayCircleOutlined,
  DownloadOutlined,
  SyncOutlined,
  BulbOutlined,
  AppstoreOutlined,
  PieChartOutlined,
  ArrowUpOutlined,
} from '@ant-design/icons'
import { motion } from 'framer-motion'
import { taskApi, documentApi, qaApi } from '@/services'
import { StatusTag, Loading } from '@/components/Common'
import type { Task, TaskStatistics, Document, QAHistory } from '@/types'
import dayjs from 'dayjs'

const { Title, Text, Paragraph } = Typography

// 动画变体
const containerVariants = {
  hidden: { opacity: 0 },
  visible: {
    opacity: 1,
    transition: { staggerChildren: 0.08 }
  }
}

const itemVariants = {
  hidden: { opacity: 0, y: 20 },
  visible: { 
    opacity: 1, 
    y: 0,
    transition: { duration: 0.4, ease: [0.4, 0, 0.2, 1] }
  }
}

const Dashboard = () => {
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [taskStats, setTaskStats] = useState<TaskStatistics | null>(null)
  const [recentTasks, setRecentTasks] = useState<Task[]>([])
  const [docCount, setDocCount] = useState(0)
  const [qaCount, setQaCount] = useState(0)
  const [docTypeStats, setDocTypeStats] = useState<{type: string, count: number}[]>([])
  const [reportLoading, setReportLoading] = useState(false)
  const [actionLoading, setActionLoading] = useState<string | null>(null)
  const [reportModalVisible, setReportModalVisible] = useState(false)
  const [reportContent, setReportContent] = useState<string>('')

  useEffect(() => {
    fetchDashboardData()
  }, [])

  const fetchDashboardData = async () => {
    setLoading(true)
    try {
      // Fetch task statistics
      const stats = await taskApi.getStatistics()
      setTaskStats(stats)

      // Fetch recent tasks
      const tasksResult = await taskApi.getTasks({ pageNum: 1, pageSize: 5 })
      setRecentTasks(tasksResult.records || [])

      // Mock document and QA counts for demo
      setDocCount(128)
      setQaCount(1024)
      
      // Mock document type distribution
      setDocTypeStats([
        { type: 'PDF', count: 45 },
        { type: 'Word', count: 32 },
        { type: 'TXT', count: 28 },
        { type: 'Markdown', count: 15 },
        { type: 'Excel', count: 8 },
      ])
    } catch (error) {
      console.error('Failed to fetch dashboard data:', error)
      // Set mock data for demo
      setTaskStats({
        total: 45,
        pending: 12,
        running: 3,
        success: 25,
        failed: 3,
        paused: 2,
      })
      setRecentTasks([
        {
          id: 1,
          name: '每日数据同步',
          type: 'SCHEDULED',
          status: 'SUCCESS',
          schedule: '0 0 2 * * ?',
          lastExecutionTime: dayjs().subtract(1, 'hour').toISOString(),
        } as Task,
        {
          id: 2,
          name: '文档向量化任务',
          type: 'AI_AUTOMATION',
          status: 'RUNNING',
          lastExecutionTime: dayjs().subtract(30, 'minute').toISOString(),
        } as Task,
        {
          id: 3,
          name: '缓存清理',
          type: 'SCHEDULED',
          status: 'PENDING',
          schedule: '0 0 3 * * ?',
          nextExecutionTime: dayjs().add(5, 'hour').toISOString(),
        } as Task,
      ])
      
      setDocTypeStats([
        { type: 'PDF', count: 45 },
        { type: 'Word', count: 32 },
        { type: 'TXT', count: 28 },
        { type: 'Markdown', count: 15 },
        { type: 'Excel', count: 8 },
      ])
    } finally {
      setLoading(false)
    }
  }

  // Quick Actions - One-click operations
  const quickActions = [
    {
      key: 'daily_report',
      title: '📊 生成日报',
      description: '一键生成今日数据分析报告',
      icon: <BarChartOutlined />,
      color: '#1677ff',
    },
    {
      key: 'weekly_report',
      title: '📈 生成周报',
      description: '生成本周综合数据报告',
      icon: <PieChartOutlined />,
      color: '#722ed1',
    },
    {
      key: 'doc_summary',
      title: '📝 批量生成摘要',
      description: 'AI为未处理文档生成摘要',
      icon: <RobotOutlined />,
      color: '#52c41a',
    },
    {
      key: 'quality_check',
      title: '🔍 知识库体检',
      description: 'AI检测知识库质量问题',
      icon: <FileSearchOutlined />,
      color: '#fa8c16',
    },
    {
      key: 'cache_refresh',
      title: '🔄 刷新缓存',
      description: '清理并刷新系统缓存',
      icon: <SyncOutlined />,
      color: '#13c2c2',
    },
    {
      key: 'vectorize_docs',
      title: '🧠 向量化文档',
      description: '为新文档生成AI向量索引',
      icon: <BulbOutlined />,
      color: '#eb2f96',
    },
  ]

  // Handle quick action click
  const handleQuickAction = async (actionKey: string) => {
    setActionLoading(actionKey)
    
    try {
      // Simulate API call
      await new Promise(resolve => setTimeout(resolve, 2000))
      
      switch (actionKey) {
        case 'daily_report':
        case 'weekly_report':
          // Generate report
          const reportType = actionKey === 'daily_report' ? '日报' : '周报'
          const mockReport = generateMockReport(reportType)
          setReportContent(mockReport)
          setReportModalVisible(true)
          message.success(`${reportType}生成成功！`)
          break
          
        case 'doc_summary':
          message.success('已启动文档摘要生成任务，处理中...')
          break
          
        case 'quality_check':
          message.success('知识库质量检测已启动，稍后查看报告')
          break
          
        case 'cache_refresh':
          message.success('缓存刷新完成！')
          break
          
        case 'vectorize_docs':
          message.success('文档向量化任务已添加到队列')
          break
          
        default:
          message.info('功能开发中...')
      }
    } catch (error) {
      message.error('操作失败，请重试')
    } finally {
      setActionLoading(null)
    }
  }

  // Generate mock report
  const generateMockReport = (type: string) => {
    const now = dayjs().format('YYYY-MM-DD HH:mm:ss')
    return `
═══════════════════════════════════════════
       📊 数据分析${type} - ${type === '日报' ? '每日' : '每周'}报告
═══════════════════════════════════════════
报告时间: ${now}

📚 文档统计
───────────────────────────────────────────
  总文档数量: ${docCount}
  今日新增: ${Math.floor(Math.random() * 10) + 5}
  已生成摘要: ${Math.floor(docCount * 0.75)} (75.0%)
  文档类型分布:
${docTypeStats.map(d => `    • ${d.type}: ${d.count}`).join('\n')}

💬 问答统计
───────────────────────────────────────────
  总问答记录: ${qaCount}
  今日新增: ${Math.floor(Math.random() * 50) + 20}
  平均满意度: 4.5 / 5.0
  
⏰ 任务调度统计
───────────────────────────────────────────
  总任务数: ${taskStats?.total || 45}
  成功率: ${((taskStats?.success || 25) / (taskStats?.total || 45) * 100).toFixed(1)}%
  
🤖 AI 智能分析
───────────────────────────────────────────
【关键发现】
1. 文档上传量较昨日增长 15%，用户活跃度提升
2. PDF类型文档占比最高，建议优化PDF解析性能
3. 问答系统响应满意度稳定在4.5分以上

【改进建议】
1. 建议对超过180天未更新的文档进行审核
2. 可增加更多文档格式支持以满足用户需求
3. 考虑增加热门问题的预设回答提升效率

═══════════════════════════════════════════
              报告生成完毕
═══════════════════════════════════════════
    `
  }

  // Download report
  const handleDownloadReport = () => {
    const blob = new Blob([reportContent], { type: 'text/plain;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `数据分析报告_${dayjs().format('YYYYMMDD_HHmmss')}.txt`
    a.click()
    URL.revokeObjectURL(url)
    message.success('报告下载成功')
  }

  // Stat cards data
  const statCards = [
    {
      title: '文档总数',
      value: docCount,
      icon: <FileTextOutlined style={{ fontSize: 24, color: '#fff' }} />,
      gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
      suffix: '份',
      trend: '+12%',
      trendUp: true,
    },
    {
      title: '问答次数',
      value: qaCount,
      icon: <QuestionCircleOutlined style={{ fontSize: 24, color: '#fff' }} />,
      gradient: 'linear-gradient(135deg, #10b981 0%, #34d399 100%)',
      suffix: '次',
      trend: '+28%',
      trendUp: true,
    },
    {
      title: '任务总数',
      value: taskStats?.total || 0,
      icon: <ScheduleOutlined style={{ fontSize: 24, color: '#fff' }} />,
      gradient: 'linear-gradient(135deg, #f59e0b 0%, #fbbf24 100%)',
      suffix: '个',
      trend: '+5%',
      trendUp: true,
    },
    {
      title: '成功率',
      value: taskStats
        ? ((taskStats.success / (taskStats.total || 1)) * 100).toFixed(1)
        : 0,
      icon: <CheckCircleOutlined style={{ fontSize: 24, color: '#fff' }} />,
      gradient: 'linear-gradient(135deg, #ec4899 0%, #f472b6 100%)',
      suffix: '%',
      trend: '+2.5%',
      trendUp: true,
    },
  ]

  // Task columns
  const taskColumns = [
    {
      title: '任务名称',
      dataIndex: 'name',
      key: 'name',
      render: (text: string, record: Task) => (
        <a onClick={() => navigate(`/tasks/${record.id}`)}>{text}</a>
      ),
    },
    {
      title: '类型',
      dataIndex: 'type',
      key: 'type',
      render: (type: string) => {
        const typeMap: Record<string, string> = {
          SCHEDULED: '定时任务',
          WORKFLOW: '工作流',
          AI_AUTOMATION: 'AI自动化',
        }
        return typeMap[type] || type
      },
    },
    {
      title: '状态',
      dataIndex: 'status',
      key: 'status',
      render: (status: string) => <StatusTag status={status} />,
    },
    {
      title: '上次执行',
      dataIndex: 'lastExecutionTime',
      key: 'lastExecutionTime',
      render: (time: string) =>
        time ? dayjs(time).format('MM-DD HH:mm') : '-',
    },
  ]

  if (loading) {
    return <Loading />
  }

  return (
    <motion.div 
      className="fade-in"
      initial="hidden"
      animate="visible"
      variants={containerVariants}
    >
      {/* 页面标题 */}
      <motion.div variants={itemVariants} className="page-header">
        <div className="page-header-icon">
          <RiseOutlined />
        </div>
        <div>
          <h2 className="page-header-title">工作台</h2>
          <p className="page-header-subtitle">欢迎回来，这是您的数据概览</p>
        </div>
      </motion.div>

      {/* Stat Cards - 现代化设计 */}
      <Row gutter={[20, 20]} style={{ marginBottom: 24 }}>
        {statCards.map((stat, index) => (
          <Col xs={24} sm={12} lg={6} key={index}>
            <motion.div variants={itemVariants}>
              <Card 
                className="stat-card" 
                hoverable
                style={{ 
                  borderRadius: 16,
                  overflow: 'hidden',
                  border: 'none',
                }}
                bodyStyle={{ padding: 24 }}
              >
                <Row align="middle" justify="space-between">
                  <Col>
                    <Text type="secondary" style={{ fontSize: 14, fontWeight: 500 }}>
                      {stat.title}
                    </Text>
                    <div style={{ marginTop: 8, display: 'flex', alignItems: 'baseline', gap: 8 }}>
                      <span style={{ 
                        fontSize: 32, 
                        fontWeight: 700, 
                        color: '#1e293b',
                        letterSpacing: '-1px',
                      }}>
                        {stat.value}
                      </span>
                      <span style={{ fontSize: 14, color: '#64748b' }}>{stat.suffix}</span>
                    </div>
                    <div style={{ 
                      marginTop: 8, 
                      display: 'flex', 
                      alignItems: 'center', 
                      gap: 4,
                      color: stat.trendUp ? '#10b981' : '#ef4444',
                      fontSize: 13,
                      fontWeight: 500,
                    }}>
                      <ArrowUpOutlined style={{ fontSize: 12 }} />
                      <span>{stat.trend} 较上周</span>
                    </div>
                  </Col>
                  <Col>
                    <motion.div
                      whileHover={{ scale: 1.1, rotate: 5 }}
                      style={{
                        width: 56,
                        height: 56,
                        borderRadius: 16,
                        background: stat.gradient,
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        boxShadow: '0 8px 20px -4px rgba(0,0,0,0.15)',
                      }}
                    >
                      {stat.icon}
                    </motion.div>
                  </Col>
                </Row>
              </Card>
            </motion.div>
          </Col>
        ))}
      </Row>

      {/* Quick Actions Panel - 现代化设计 */}
      <motion.div variants={itemVariants}>
        <Card 
          title={
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div style={{
                width: 32,
                height: 32,
                borderRadius: 10,
                background: 'linear-gradient(135deg, #f59e0b 0%, #fbbf24 100%)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}>
                <ThunderboltOutlined style={{ color: '#fff', fontSize: 16 }} />
              </div>
              <span style={{ fontWeight: 600, fontSize: 16 }}>快速操作</span>
              <Tag color="orange" style={{ borderRadius: 6 }}>一键执行</Tag>
            </div>
          }
          style={{ marginBottom: 24, borderRadius: 16 }}
          bodyStyle={{ padding: '20px 24px' }}
        >
          <Row gutter={[16, 16]}>
            {quickActions.map((action, idx) => (
              <Col xs={24} sm={12} md={8} lg={4} key={action.key}>
                <motion.div
                  whileHover={{ y: -4, scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  transition={{ duration: 0.2 }}
                >
                  <Card
                    size="small"
                    className="action-card"
                    style={{ 
                      textAlign: 'center',
                      cursor: 'pointer',
                      height: '100%',
                    }}
                    bodyStyle={{ padding: '20px 12px' }}
                    onClick={() => handleQuickAction(action.key)}
                  >
                    {actionLoading === action.key ? (
                      <Spin />
                    ) : (
                      <>
                        <div 
                          className="action-icon"
                          style={{ background: `${action.color}15` }}
                        >
                          <span style={{ fontSize: 24, color: action.color }}>
                            {action.icon}
                          </span>
                        </div>
                        <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 4, color: '#1e293b' }}>
                          {action.title}
                        </div>
                        <Text type="secondary" style={{ fontSize: 11, lineHeight: 1.4 }}>
                          {action.description}
                        </Text>
                      </>
                    )}
                  </Card>
                </motion.div>
              </Col>
            ))}
          </Row>
        </Card>
      </motion.div>

      <Row gutter={[20, 20]}>
        {/* Document Type Distribution - 现代化设计 */}
        <Col xs={24} lg={8}>
          <motion.div variants={itemVariants}>
            <Card 
              title={
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <PieChartOutlined style={{ color: '#667eea' }} />
                  <span style={{ fontWeight: 600 }}>文档类型分布</span>
                </div>
              }
              style={{ borderRadius: 16, height: '100%' }}
            >
              <Space direction="vertical" style={{ width: '100%' }} size={16}>
                {docTypeStats.map((item, index) => {
                  const colors = ['#667eea', '#10b981', '#f59e0b', '#ec4899', '#06b6d4']
                  const percent = (item.count / docCount) * 100
                  return (
                    <motion.div 
                      key={item.type}
                      initial={{ opacity: 0, x: -20 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: index * 0.1 }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                        <Space>
                          <div style={{ 
                            width: 10, 
                            height: 10, 
                            borderRadius: 3, 
                            backgroundColor: colors[index % colors.length] 
                          }} />
                          <Text style={{ fontWeight: 500 }}>{item.type}</Text>
                        </Space>
                        <Text strong style={{ color: '#1e293b' }}>{item.count} <span style={{ color: '#94a3b8', fontWeight: 400 }}>({percent.toFixed(1)}%)</span></Text>
                      </div>
                      <div className="modern-progress">
                        <Progress
                          percent={percent}
                          showInfo={false}
                          strokeColor={colors[index % colors.length]}
                          trailColor="#f1f5f9"
                          size="small"
                          style={{ marginBottom: 0 }}
                        />
                      </div>
                    </motion.div>
                  )
                })}
              </Space>
            </Card>
          </motion.div>
        </Col>

        {/* Task Status Overview - 现代化设计 */}
        <Col xs={24} lg={8}>
          <motion.div variants={itemVariants}>
            <Card 
              title={
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <ScheduleOutlined style={{ color: '#f59e0b' }} />
                  <span style={{ fontWeight: 600 }}>任务状态分布</span>
                </div>
              }
              extra={<a onClick={() => navigate('/tasks')} style={{ fontWeight: 500 }}>查看全部</a>}
              style={{ borderRadius: 16, height: '100%' }}
            >
              <Space direction="vertical" style={{ width: '100%' }} size={20}>
                {[
                  { label: '待执行', value: taskStats?.pending || 0, color: '#94a3b8' },
                  { label: '运行中', value: taskStats?.running || 0, color: '#667eea' },
                  { label: '已成功', value: taskStats?.success || 0, color: '#10b981' },
                  { label: '已失败', value: taskStats?.failed || 0, color: '#ef4444' },
                ].map((item, idx) => (
                  <motion.div 
                    key={item.label}
                    initial={{ opacity: 0, x: -20 }}
                    animate={{ opacity: 1, x: 0 }}
                    transition={{ delay: idx * 0.1 }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                      <Space>
                        <div style={{ 
                          width: 8, 
                          height: 8, 
                          borderRadius: '50%', 
                          backgroundColor: item.color 
                        }} />
                        <Text style={{ fontWeight: 500 }}>{item.label}</Text>
                      </Space>
                      <Text strong style={{ color: '#1e293b' }}>{item.value}</Text>
                    </div>
                    <Progress
                      percent={(item.value / (taskStats?.total || 1)) * 100}
                      showInfo={false}
                      strokeColor={item.color}
                      trailColor="#f1f5f9"
                      size="small"
                    />
                  </motion.div>
                ))}
              </Space>
            </Card>
          </motion.div>
        </Col>

        {/* Recent Tasks - 现代化设计 */}
        <Col xs={24} lg={16}>
          <motion.div variants={itemVariants}>
            <Card 
              title={
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <ClockCircleOutlined style={{ color: '#10b981' }} />
                  <span style={{ fontWeight: 600 }}>最近任务</span>
                </div>
              }
              extra={<a onClick={() => navigate('/tasks')} style={{ fontWeight: 500 }}>查看全部</a>}
              style={{ borderRadius: 16 }}
              bodyStyle={{ padding: '0 24px 24px' }}
            >
              <div className="modern-table">
                <Table
                  dataSource={recentTasks}
                  columns={taskColumns}
                  rowKey="id"
                  pagination={false}
                  size="middle"
                />
              </div>
            </Card>
          </motion.div>
        </Col>
      </Row>

      {/* Report Modal */}
      <Modal
        title={
          <Space>
            <BarChartOutlined />
            数据分析报告
          </Space>
        }
        open={reportModalVisible}
        onCancel={() => setReportModalVisible(false)}
        width={800}
        footer={[
          <Button key="close" onClick={() => setReportModalVisible(false)}>
            关闭
          </Button>,
          <Button 
            key="download" 
            type="primary" 
            icon={<DownloadOutlined />}
            onClick={handleDownloadReport}
          >
            下载报告
          </Button>,
        ]}
      >
        <pre style={{ 
          background: '#f5f5f5', 
          padding: 16, 
          borderRadius: 8,
          maxHeight: 500,
          overflow: 'auto',
          fontSize: 13,
          lineHeight: 1.6,
          fontFamily: 'Monaco, Consolas, monospace'
        }}>
          {reportContent}
        </pre>
      </Modal>
    </motion.div>
  )
}

export default Dashboard
