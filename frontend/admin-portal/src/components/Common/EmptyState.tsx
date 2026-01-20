import { Empty, Button } from 'antd'
import { PlusOutlined } from '@ant-design/icons'

interface EmptyStateProps {
  description?: string
  showAction?: boolean
  actionText?: string
  onAction?: () => void
}

const EmptyState = ({
  description = '暂无数据',
  showAction = false,
  actionText = '立即创建',
  onAction,
}: EmptyStateProps) => {
  return (
    <div style={{ padding: '40px 0' }}>
      <Empty description={description}>
        {showAction && onAction && (
          <Button type="primary" icon={<PlusOutlined />} onClick={onAction}>
            {actionText}
          </Button>
        )}
      </Empty>
    </div>
  )
}

export default EmptyState
