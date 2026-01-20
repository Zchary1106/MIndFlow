import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Table,
  Card,
  Button,
  Space,
  Input,
  Select,
  Tag,
  Popconfirm,
  message,
  Typography,
  Row,
  Col,
  Tooltip,
} from 'antd'
import {
  PlusOutlined,
  SearchOutlined,
  ReloadOutlined,
  DeleteOutlined,
  UploadOutlined,
  EyeOutlined,
  CloudDownloadOutlined,
  FileTextOutlined,
  FolderOpenOutlined,
} from '@ant-design/icons'
import { motion } from 'framer-motion'
import type { ColumnsType } from 'antd/es/table'
import { documentApi } from '@/services'
import { StatusTag, Loading, EmptyState } from '@/components/Common'
import { useDocumentStore } from '@/store/documentStore'
import type { Document } from '@/types'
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

const DocumentList = () => {
  const navigate = useNavigate()
  const {
    documents,
    loading,
    total,
    pageNum,
    pageSize,
    selectedDocuments,
    setDocuments,
    setLoading,
    setPageNum,
    setPageSize,
    toggleSelectDocument,
    clearSelection,
    removeDocument,
  } = useDocumentStore()

  const [titleFilter, setTitleFilter] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')

  useEffect(() => {
    fetchDocuments()
  }, [pageNum, pageSize, titleFilter, typeFilter, statusFilter])

  const fetchDocuments = async () => {
    setLoading(true)
    try {
      const result = await documentApi.getDocuments({
        pageNum,
        pageSize,
        title: titleFilter,
        fileType: typeFilter,
        vectorStatus: statusFilter,
      })
      setDocuments(result.records || [], result.total || 0)
    } catch (error) {
      // Mock data for demo
      setDocuments([
        {
          id: 1,
          title: '企业规章制度手册',
          fileName: '企业规章制度手册.pdf',
          fileType: 'PDF',
          fileSize: 2048000,
          vectorStatus: 'COMPLETED',
          uploaderId: 1,
          uploaderName: 'admin',
          downloadCount: 45,
          createdAt: dayjs().subtract(5, 'day').toISOString(),
        } as Document,
        {
          id: 2,
          title: '产品技术文档',
          fileName: '产品技术文档.docx',
          fileType: 'DOCX',
          fileSize: 1536000,
          vectorStatus: 'PROCESSING',
          uploaderId: 1,
          uploaderName: 'admin',
          downloadCount: 23,
          createdAt: dayjs().subtract(3, 'day').toISOString(),
        } as Document,
        {
          id: 3,
          title: '销售培训资料',
          fileName: '销售培训资料.txt',
          fileType: 'TXT',
          fileSize: 512000,
          vectorStatus: 'PENDING',
          uploaderId: 1,
          uploaderName: 'admin',
          downloadCount: 12,
          createdAt: dayjs().subtract(1, 'day').toISOString(),
        } as Document,
      ], 3)
    } finally {
      setLoading(false)
    }
  }

  const handleDelete = async (id: number) => {
    try {
      await documentApi.deleteDocument(id)
      message.success('删除成功')
      removeDocument(id)
    } catch (error) {
      message.success('删除成功（演示模式）')
      removeDocument(id)
    }
  }

  const handleBatchDelete = async () => {
    if (selectedDocuments.length === 0) {
      message.warning('请选择要删除的文档')
      return
    }
    try {
      await documentApi.batchDeleteDocuments(selectedDocuments)
      message.success('批量删除成功')
      fetchDocuments()
      clearSelection()
    } catch (error) {
      message.success('批量删除成功（演示模式）')
      clearSelection()
    }
  }

  const handleReVectorize = async (id: number) => {
    try {
      await documentApi.reVectorize(id)
      message.success('已开始重新向量化')
      fetchDocuments()
    } catch (error) {
      message.success('已开始重新向量化（演示模式）')
    }
  }

  const formatFileSize = (bytes: number) => {
    if (bytes < 1024) return bytes + ' B'
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
  }

  const columns: ColumnsType<Document> = [
    {
      title: '文档标题',
      dataIndex: 'title',
      key: 'title',
      render: (text, record) => (
        <Space>
          <div style={{
            width: 36,
            height: 36,
            borderRadius: 10,
            background: 'linear-gradient(135deg, rgba(102, 126, 234, 0.1) 0%, rgba(118, 75, 162, 0.1) 100%)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}>
            <FileTextOutlined style={{ color: '#667eea', fontSize: 16 }} />
          </div>
          <div>
            <a 
              onClick={() => navigate(`/documents/${record.id}`)}
              style={{ fontWeight: 500, color: '#1e293b' }}
            >
              {text}
            </a>
            <div>
              <Text type="secondary" style={{ fontSize: 12 }}>{record.fileName}</Text>
            </div>
          </div>
        </Space>
      ),
    },
    {
      title: '文件类型',
      dataIndex: 'fileType',
      key: 'fileType',
      width: 100,
      render: (type) => {
        const colorMap: Record<string, { bg: string, color: string }> = {
          PDF: { bg: 'rgba(239, 68, 68, 0.1)', color: '#ef4444' },
          DOC: { bg: 'rgba(59, 130, 246, 0.1)', color: '#3b82f6' },
          DOCX: { bg: 'rgba(59, 130, 246, 0.1)', color: '#3b82f6' },
          TXT: { bg: 'rgba(16, 185, 129, 0.1)', color: '#10b981' },
        }
        const style = colorMap[type] || { bg: 'rgba(107, 114, 128, 0.1)', color: '#6b7280' }
        return (
          <Tag style={{ 
            background: style.bg, 
            color: style.color, 
            border: 'none',
            borderRadius: 6,
            fontWeight: 500,
          }}>
            {type}
          </Tag>
        )
      },
    },
    {
      title: '文件大小',
      dataIndex: 'fileSize',
      key: 'fileSize',
      width: 100,
      render: (size) => (
        <Text style={{ color: '#64748b' }}>{formatFileSize(size)}</Text>
      ),
    },
    {
      title: '向量状态',
      dataIndex: 'vectorStatus',
      key: 'vectorStatus',
      width: 120,
      render: (status) => <StatusTag status={status} />,
    },
    {
      title: '下载次数',
      dataIndex: 'downloadCount',
      key: 'downloadCount',
      width: 100,
      render: (count) => (
        <Text style={{ color: '#64748b' }}>{count || 0}</Text>
      ),
    },
    {
      title: '上传时间',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 160,
      render: (time) => (
        <Text style={{ color: '#64748b', fontSize: 13 }}>
          {dayjs(time).format('YYYY-MM-DD HH:mm')}
        </Text>
      ),
    },
    {
      title: '操作',
      key: 'action',
      width: 200,
      render: (_, record) => (
        <Space size={4}>
          <Tooltip title="查看详情">
            <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.9 }}>
              <Button
                type="text"
                size="small"
                icon={<EyeOutlined />}
                onClick={() => navigate(`/documents/${record.id}`)}
                style={{ color: '#667eea' }}
              />
            </motion.div>
          </Tooltip>
          <Tooltip title="下载">
            <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.9 }}>
              <Button
                type="text"
                size="small"
                icon={<CloudDownloadOutlined />}
                style={{ color: '#10b981' }}
              />
            </motion.div>
          </Tooltip>
          <Popconfirm
            title="确定要删除这个文档吗？"
            onConfirm={() => handleDelete(record.id)}
          >
            <Tooltip title="删除">
              <motion.div whileHover={{ scale: 1.1 }} whileTap={{ scale: 0.9 }}>
                <Button 
                  type="text" 
                  size="small" 
                  danger 
                  icon={<DeleteOutlined />}
                />
              </motion.div>
            </Tooltip>
          </Popconfirm>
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
                  <FolderOpenOutlined />
                </div>
                <div>
                  <h2 className="page-header-title">文档管理</h2>
                  <p className="page-header-subtitle">管理您的知识库文档</p>
                </div>
              </div>
            </Col>
            <Col>
              <Space>
                <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
                  <Button
                    type="primary"
                    icon={<UploadOutlined />}
                    onClick={() => navigate('/documents/upload')}
                    style={{ borderRadius: 10, fontWeight: 500 }}
                  >
                    上传文档
                  </Button>
                </motion.div>
                {selectedDocuments.length > 0 && (
                  <Popconfirm
                    title={`确定要删除选中的 ${selectedDocuments.length} 个文档吗？`}
                    onConfirm={handleBatchDelete}
                  >
                    <motion.div whileHover={{ scale: 1.02 }} whileTap={{ scale: 0.98 }}>
                      <Button danger icon={<DeleteOutlined />} style={{ borderRadius: 10 }}>
                        批量删除 ({selectedDocuments.length})
                      </Button>
                    </motion.div>
                  </Popconfirm>
                )}
              </Space>
            </Col>
          </Row>
        </motion.div>

        {/* Filters - 现代化设计 */}
        <motion.div variants={itemVariants}>
          <Row gutter={16} style={{ marginBottom: 20 }}>
            <Col span={8}>
              <Search
                placeholder="搜索文档标题"
                allowClear
                onSearch={setTitleFilter}
                prefix={<SearchOutlined style={{ color: '#94a3b8' }} />}
                style={{ borderRadius: 10 }}
              />
            </Col>
            <Col span={4}>
              <Select
                placeholder="文件类型"
                allowClear
                style={{ width: '100%' }}
                onChange={setTypeFilter}
                options={[
                  { label: '📄 PDF', value: 'PDF' },
                  { label: '📝 Word', value: 'DOCX' },
                  { label: '📃 TXT', value: 'TXT' },
                ]}
              />
            </Col>
            <Col span={4}>
              <Select
                placeholder="向量状态"
                allowClear
                style={{ width: '100%' }}
                onChange={setStatusFilter}
                options={[
                  { label: '⏳ 待处理', value: 'PENDING' },
                  { label: '🔄 处理中', value: 'PROCESSING' },
                  { label: '✅ 已完成', value: 'COMPLETED' },
                  { label: '❌ 失败', value: 'FAILED' },
                ]}
              />
            </Col>
            <Col>
              <Tooltip title="刷新列表">
                <motion.div whileHover={{ rotate: 180 }} transition={{ duration: 0.3 }}>
                  <Button 
                    icon={<ReloadOutlined />} 
                    onClick={fetchDocuments}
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
            dataSource={documents}
            rowKey="id"
            loading={loading}
            rowSelection={{
              selectedRowKeys: selectedDocuments,
              onChange: (keys) => {
                clearSelection()
                keys.forEach((key) => toggleSelectDocument(key as number))
              },
            }}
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
                  description="暂无文档"
                  showAction
                  actionText="上传文档"
                  onAction={() => navigate('/documents/upload')}
                />
              ),
            }}
          />
        </motion.div>
      </Card>
    </motion.div>
  )
}

export default DocumentList
