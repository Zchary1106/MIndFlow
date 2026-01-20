import { Tag } from 'antd'
import {
  CheckCircleOutlined,
  CloseCircleOutlined,
  SyncOutlined,
  ClockCircleOutlined,
  PauseCircleOutlined,
  MinusCircleOutlined,
} from '@ant-design/icons'

type StatusType = 
  | 'PENDING' 
  | 'RUNNING' 
  | 'SUCCESS' 
  | 'FAILED' 
  | 'CANCELLED' 
  | 'PAUSED'
  | 'PROCESSING'
  | 'COMPLETED'

interface StatusTagProps {
  status: StatusType | string
  showIcon?: boolean
}

const statusConfig: Record<string, { color: string; icon: React.ReactNode; text: string }> = {
  PENDING: { color: 'default', icon: <ClockCircleOutlined />, text: '待执行' },
  RUNNING: { color: 'processing', icon: <SyncOutlined spin />, text: '运行中' },
  PROCESSING: { color: 'processing', icon: <SyncOutlined spin />, text: '处理中' },
  SUCCESS: { color: 'success', icon: <CheckCircleOutlined />, text: '成功' },
  COMPLETED: { color: 'success', icon: <CheckCircleOutlined />, text: '已完成' },
  FAILED: { color: 'error', icon: <CloseCircleOutlined />, text: '失败' },
  CANCELLED: { color: 'default', icon: <MinusCircleOutlined />, text: '已取消' },
  PAUSED: { color: 'warning', icon: <PauseCircleOutlined />, text: '已暂停' },
}

const StatusTag = ({ status, showIcon = true }: StatusTagProps) => {
  const config = statusConfig[status] || { 
    color: 'default', 
    icon: <ClockCircleOutlined />, 
    text: status 
  }

  return (
    <Tag color={config.color} icon={showIcon ? config.icon : undefined}>
      {config.text}
    </Tag>
  )
}

export default StatusTag
