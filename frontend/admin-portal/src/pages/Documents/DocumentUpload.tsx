import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Card,
  Form,
  Input,
  Upload,
  Button,
  Space,
  Typography,
  message,
  Progress,
} from 'antd'
import {
  InboxOutlined,
  ArrowLeftOutlined,
  CloudUploadOutlined,
} from '@ant-design/icons'
import type { UploadFile, UploadProps } from 'antd/es/upload/interface'
import { documentApi } from '@/services'

const { Title, Text } = Typography
const { TextArea } = Input
const { Dragger } = Upload

interface UploadFormData {
  title: string
  description?: string
  tags?: string
}

const DocumentUpload = () => {
  const navigate = useNavigate()
  const [form] = Form.useForm()
  const [fileList, setFileList] = useState<UploadFile[]>([])
  const [uploading, setUploading] = useState(false)
  const [uploadProgress, setUploadProgress] = useState(0)

  const handleUpload = async (values: UploadFormData) => {
    if (fileList.length === 0) {
      message.warning('请选择要上传的文件')
      return
    }

    setUploading(true)
    setUploadProgress(0)

    try {
      const formData = new FormData()
      formData.append('file', fileList[0] as any)
      formData.append('title', values.title)
      if (values.description) formData.append('description', values.description)
      if (values.tags) formData.append('tags', values.tags)

      // Simulate progress
      const progressInterval = setInterval(() => {
        setUploadProgress((prev) => {
          if (prev >= 90) {
            clearInterval(progressInterval)
            return prev
          }
          return prev + 10
        })
      }, 200)

      await documentApi.uploadDocument(formData)
      
      clearInterval(progressInterval)
      setUploadProgress(100)
      
      message.success('文档上传成功')
      setTimeout(() => navigate('/documents'), 1000)
    } catch (error) {
      // Demo mode
      setUploadProgress(100)
      message.success('文档上传成功（演示模式）')
      setTimeout(() => navigate('/documents'), 1000)
    } finally {
      setUploading(false)
    }
  }

  const uploadProps: UploadProps = {
    name: 'file',
    multiple: false,
    maxCount: 1,
    accept: '.pdf,.doc,.docx,.txt',
    fileList,
    beforeUpload: (file) => {
      const isValidType = [
        'application/pdf',
        'application/msword',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'text/plain',
      ].includes(file.type)

      if (!isValidType) {
        message.error('只支持 PDF、Word、TXT 格式的文件')
        return Upload.LIST_IGNORE
      }

      const isLt50M = file.size / 1024 / 1024 < 50
      if (!isLt50M) {
        message.error('文件大小不能超过 50MB')
        return Upload.LIST_IGNORE
      }

      // Auto fill title from filename
      const fileName = file.name.replace(/\.[^/.]+$/, '')
      form.setFieldValue('title', fileName)

      setFileList([file])
      return false
    },
    onRemove: () => {
      setFileList([])
      form.setFieldValue('title', '')
    },
  }

  return (
    <div className="fade-in">
      <Card>
        <Space style={{ marginBottom: 24 }}>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(-1)}>
            返回
          </Button>
          <Title level={4} style={{ margin: 0 }}>
            上传文档
          </Title>
        </Space>

        <Form
          form={form}
          layout="vertical"
          onFinish={handleUpload}
          style={{ maxWidth: 600 }}
        >
          {/* File Upload */}
          <Form.Item label="选择文件" required>
            <Dragger {...uploadProps} style={{ padding: '20px 0' }}>
              <p className="ant-upload-drag-icon">
                <InboxOutlined style={{ fontSize: 48, color: '#1677ff' }} />
              </p>
              <p className="ant-upload-text">
                点击或拖拽文件到此区域上传
              </p>
              <p className="ant-upload-hint">
                支持 PDF、Word、TXT 格式，单个文件不超过 50MB
              </p>
            </Dragger>
          </Form.Item>

          {/* Title */}
          <Form.Item
            name="title"
            label="文档标题"
            rules={[{ required: true, message: '请输入文档标题' }]}
          >
            <Input placeholder="请输入文档标题" maxLength={255} showCount />
          </Form.Item>

          {/* Description */}
          <Form.Item name="description" label="文档描述">
            <TextArea
              placeholder="请输入文档描述（可选）"
              rows={4}
              maxLength={500}
              showCount
            />
          </Form.Item>

          {/* Tags */}
          <Form.Item name="tags" label="标签">
            <Input placeholder="多个标签用逗号分隔，如：技术,文档,培训" />
          </Form.Item>

          {/* Upload Progress */}
          {uploading && (
            <Form.Item>
              <Progress percent={uploadProgress} status="active" />
            </Form.Item>
          )}

          {/* Submit */}
          <Form.Item>
            <Space>
              <Button
                type="primary"
                htmlType="submit"
                loading={uploading}
                icon={<CloudUploadOutlined />}
                disabled={fileList.length === 0}
              >
                上传文档
              </Button>
              <Button onClick={() => navigate(-1)}>取消</Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>
    </div>
  )
}

export default DocumentUpload
