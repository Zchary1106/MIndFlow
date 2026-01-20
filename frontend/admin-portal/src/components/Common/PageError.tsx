import React from 'react';
import { Result, Button } from 'antd';
import { ReloadOutlined, HomeOutlined } from '@ant-design/icons';

interface PageErrorProps {
  title?: string;
  subTitle?: string;
  onRetry?: () => void;
}

/**
 * Page Error - 页面级错误展示组件
 * 
 * 用于页面加载失败、数据获取失败等场景
 */
const PageError: React.FC<PageErrorProps> = ({
  title = '加载失败',
  subTitle = '页面加载遇到问题，请重试',
  onRetry,
}) => {
  const handleGoHome = () => {
    window.location.href = '/';
  };

  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        minHeight: 400,
        padding: 24,
      }}
    >
      <Result
        status="error"
        title={title}
        subTitle={subTitle}
        extra={[
          onRetry && (
            <Button
              key="retry"
              type="primary"
              icon={<ReloadOutlined />}
              onClick={onRetry}
            >
              重试
            </Button>
          ),
          <Button key="home" icon={<HomeOutlined />} onClick={handleGoHome}>
            返回首页
          </Button>,
        ].filter(Boolean)}
      />
    </div>
  );
};

export default PageError;
