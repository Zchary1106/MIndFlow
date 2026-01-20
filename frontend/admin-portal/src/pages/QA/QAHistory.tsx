import { useEffect, useState } from 'react'
import {
  Card,
  Table,
  Typography,
  Space,
  Button,
  DatePicker,
  Rate,
  Tag,
  Modal,
  Descriptions,
} from 'antd'
import {
  SearchOutlined,
  EyeOutlined,
  DeleteOutlined,
  FileTextOutlined,
} from '@ant-design/icons'
import type { ColumnsType } from 'antd/es/table'
import { qaApi } from '@/services'
import type { QAHistory } from '@/types'
import dayjs from 'dayjs'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

const QAHistoryPage = () => {
  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<QAHistory[]>([])
  const [total, setTotal] = useState(0)
  const [pageNum, setPageNum] = useState(1)
  const [pageSize, setPageSize] = useState(10)
  const [detailVisible, setDetailVisible] = useState(false)
  const [currentRecord, setCurrentRecord] = useState<QAHistory | null>(null)

  useEffect(() => {
    fetchHistory()
  }, [pageNum, pageSize])

  const fetchHistory = async () => {
    setLoading(true)
    try {
      const result = await qaApi.getHistory({ pageNum, pageSize })
      setData(result.records || [])
      setTotal(result.total || 0)
    } catch (error) {
      // Mock data for demo
      setData([
        {
          id: 1,
          userId: 1,
          question: '公司的年假政策是什么？',
          answer: '根据公司规定，员工入职满一年后可享受5天年假，每增加一年工龄增加1天，最多15天。',
          sourceDocuments: [
            { documentId: 1, documentTitle: '员工手册', snippet: '...', similarity: 0.92 },
          ],
          model: 'claude-3-opus',
          tokensUsed: 256,
          responseTimeMs: 1200,
          rating: 5,
          feedback: '',
          createdAt: dayjs().subtract(1, 'hour').toISOString(),
        },
        {
          id: 2,
          userId: 1,
          question: '如何申请加班？',
          answer: '加班申请需要提前一天通过OA系统提交，填写加班时间和原因，经部门主管审批后生效。',
          sourceDocuments: [
            { documentId: 2, documentTitle: '考勤管理制度', snippet: '...', similarity: 0.88 },
          ],
          model: 'gpt-4',
          tokensUsed: 189,
          responseTimeMs: 980,
          rating: 4,
          feedback: '',
          createdAt: dayjs().subtract(3, 'hour').toISOString(),
        },
        {
          id: 3,
          userId: 1,
          question: '产品的技术架构是什么？',
          answer: '产品采用微服务架构，前端使用React，后端使用Spring Cloud，数据库使用MySQL和Redis。',
          sourceDocuments: [
            { documentId: 3, documentTitle: '技术架构文档', snippet: '...', similarity: 0.95 },
          ],
          model: 'claude-3-opus',
          tokensUsed: 312,
          responseTimeMs: 1450,
          rating: 0,
          feedback: '',
          createdAt: dayjs().subtract(1, 'day').toISOString(),
        },
      ])
      setTotal(3)
    } finally {
      setLoading(false)
    }
  }

  const showDetail = (record: QAHistory) => {
    setCurrentRecord(record)
    setDetailVisible(true)
  }

  const columns: ColumnsType<QAHistory> = [
    {
      title: '问题',
      dataIndex: 'question',
      key: 'question',
      ellipsis: true,
      render: (text) => (
        <Paragraph ellipsis={{ rows: 2 }} style={{ margin: 0 }}>
          {text}
        </Paragraph>
      ),
    },
    {
      title: '模型',
      dataIndex: 'model',
      key: 'model',
      width: 120,
      render: (model) => <Tag color="blue">{model}</Tag>,
    },
    {
      title: 'Tokens',
      dataIndex: 'tokensUsed',
      key: 'tokensUsed',
      width: 80,
    },
    {
      title: '响应时间',
      dataIndex: 'responseTimeMs',
      key: 'responseTimeMs',
      width: 100,
      render: (ms) => `${ms}ms`,
    },
    {
      title: '评分',
      dataIndex: 'rating',
      key: 'rating',
      width: 150,
      render: (rating) => <Rate disabled value={rating} style={{ fontSize: 14 }} />,
    },
    {
      title: '时间',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 160,
      render: (time) => dayjs(time).format('YYYY-MM-DD HH:mm'),
    },
    {
      title: '操作',
      key: 'action',
      width: 100,
      render: (_, record) => (
        <Button
          type="link"
          size="small"
          icon={<EyeOutlined />}
          onClick={() => showDetail(record)}
        >
          详情
        </Button>
      ),
    },
  ]

  return (
    <div className="fade-in">
      <Card>
        <Space style={{ marginBottom: 16 }} wrap>
          <Title level={4} style={{ margin: 0 }}>问答历史</Title>
          <RangePicker />
          <Button icon={<SearchOutlined />}>筛选</Button>
        </Space>

        <Table
          columns={columns}
          dataSource={data}
          rowKey="id"
          loading={loading}
          pagination={{
            current: pageNum,
            pageSize: pageSize,
            total: total,
            showSizeChanger: true,
            showQuickJumper: true,
            showTotal: (total) => `共 ${total} 条`,
            onChange: (page, size) => {
              setPageNum(page)
              if (size !== pageSize) setPageSize(size)
            },
          }}
        />
      </Card>

      {/* Detail Modal */}
      <Modal
        title="问答详情"
        open={detailVisible}
        onCancel={() => setDetailVisible(false)}
        footer={null}
        width={700}
      >
        {currentRecord && (
          <Descriptions column={1} bordered size="small">
            <Descriptions.Item label="问题">
              {currentRecord.question}
            </Descriptions.Item>
            <Descriptions.Item label="回答">
              <Paragraph style={{ whiteSpace: 'pre-wrap', margin: 0 }}>
                {currentRecord.answer}
              </Paragraph>
            </Descriptions.Item>
            <Descriptions.Item label="引用来源">
              {currentRecord.sourceDocuments?.map((doc, idx) => (
                <Tag key={idx} icon={<FileTextOutlined />} color="blue">
                  {doc.documentTitle} ({(doc.similarity * 100).toFixed(0)}%)
                </Tag>
              ))}
            </Descriptions.Item>
            <Descriptions.Item label="模型">{currentRecord.model}</Descriptions.Item>
            <Descriptions.Item label="Token 使用">{currentRecord.tokensUsed}</Descriptions.Item>
            <Descriptions.Item label="响应时间">{currentRecord.responseTimeMs}ms</Descriptions.Item>
            <Descriptions.Item label="评分">
              <Rate disabled value={currentRecord.rating} />
            </Descriptions.Item>
            <Descriptions.Item label="时间">
              {dayjs(currentRecord.createdAt).format('YYYY-MM-DD HH:mm:ss')}
            </Descriptions.Item>
          </Descriptions>
        )}
      </Modal>
    </div>
  )
}

export default QAHistoryPage
